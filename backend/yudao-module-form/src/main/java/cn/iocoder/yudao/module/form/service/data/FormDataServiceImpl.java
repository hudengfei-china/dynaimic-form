package cn.iocoder.yudao.module.form.service.data;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.bpm.api.task.BpmProcessInstanceApi;
import cn.iocoder.yudao.module.bpm.api.task.dto.BpmProcessInstanceCreateReqDTO;
import cn.iocoder.yudao.module.form.controller.admin.data.vo.FormDataCompareVO;
import cn.iocoder.yudao.module.form.controller.admin.data.vo.FormDataDetailVO;
import cn.iocoder.yudao.module.form.controller.admin.data.vo.FormDataDiffVO;
import cn.iocoder.yudao.module.form.controller.admin.data.vo.FormDataPageReqVO;
import cn.iocoder.yudao.module.form.controller.admin.data.vo.FormDataPageVO;
import cn.iocoder.yudao.module.form.dal.dataobject.data.FormDataDO;
import cn.iocoder.yudao.module.form.dal.dataobject.data.FormDataVersionDO;
import cn.iocoder.yudao.module.form.dal.dataobject.template.FormTemplateDO;
import cn.iocoder.yudao.module.form.dal.dataobject.version.FormTemplateVersionDO;
import cn.iocoder.yudao.module.form.dal.mysql.data.FormDataMapper;
import cn.iocoder.yudao.module.form.dal.mysql.data.FormDataVersionMapper;
import cn.iocoder.yudao.module.form.dal.mysql.template.FormTemplateMapper;
import cn.iocoder.yudao.module.form.dal.mysql.version.FormTemplateVersionMapper;
import cn.iocoder.yudao.module.form.enums.ErrorCodeConstants;
import cn.iocoder.yudao.module.form.enums.FormConstants;
import cn.iocoder.yudao.module.form.framework.permission.FormTemplatePermissionHelper;
import cn.iocoder.yudao.module.form.framework.schema.FormDataValidator;
import cn.iocoder.yudao.module.form.framework.schema.FormSchemaConverter;
import cn.iocoder.yudao.module.form.framework.schema.SchemaField;
import cn.iocoder.yudao.module.system.api.dict.DictDataApi;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

/**
 * 表单数据 Service 实现
 */
@Service
@Slf4j
public class FormDataServiceImpl implements FormDataService {

    @Resource
    private FormDataMapper formDataMapper;
    @Resource
    private FormDataVersionMapper formDataVersionMapper;
    @Resource
    private FormTemplateMapper formTemplateMapper;
    @Resource
    private FormTemplateVersionMapper formTemplateVersionMapper;
    @Resource
    private BpmProcessInstanceApi bpmProcessInstanceApi;
    @Resource
    private FormDataValidator formDataValidator;
    @Resource
    private FormSchemaConverter formSchemaConverter;
    @Resource
    private DictDataApi dictDataApi;
    @Resource
    private AdminUserApi adminUserApi;
    @Resource
    private FormTemplatePermissionHelper permissionHelper;

    @Value("${form.data-approval.process-definition-key:cjk_dtbd}")
    private String processDefinitionKey;

    @Override
    public FormDataPageVO pageData(String templateCodeOrId, FormDataPageReqVO reqVO) {
        FormTemplateDO template = resolveTemplate(templateCodeOrId);
        // 查看权限：模板配了权限矩阵时按当前用户角色校验（未配置 / 超管恒放行）
        requireView(template);

        // 列定义按「上线版本」解析：未上线回退草稿（此时必然没有数据行，仅预览）
        FormTemplateVersionDO published = findPublishedVersion(template);
        List<SchemaField> schemaFields = schemaFieldsOf(template, published);

        FormDataPageVO vo = new FormDataPageVO();
        vo.setFormTemplateId(template.getId());
        vo.setFormCode(template.getCode());
        vo.setSubjectType(template.getSubjectType());
        vo.setCurrentVersionId(published == null ? null : published.getId());
        vo.setCurrentVersion(published == null ? null : template.getCurrentVersion());

        // 场景库课题：5 项前置信息排在最前；metaFields 单独返回，前端需要分组表头时按它取
        List<SchemaField> metaFields = metaFieldsOf(template.getSubjectType());
        List<SchemaField> columns = new ArrayList<>(metaFields);
        columns.addAll(listColumns(schemaFields));
        vo.setMetaFields(metaFields);
        vo.setColumns(columns);

        PageResult<FormDataDO> page = formDataMapper.selectPage(template.getId(), reqVO);
        vo.setTotal(page.getTotal());
        vo.setPageNo(reqVO.getPageNo() == null ? 1 : reqVO.getPageNo());
        vo.setPageSize(reqVO.getPageSize() == null ? 10 : reqVO.getPageSize());

        // 快照一次批量取；字典「值→文案」整页共享一份缓存（同页多行常引用同几个字典）
        Map<Long, FormDataVersionDO> snapshots = loadSnapshots(page.getList());
        Map<String, Map<String, String>> dictCache = new LinkedHashMap<>();
        List<FormDataPageVO.Row> rows = new ArrayList<>(page.getList().size());
        for (FormDataDO entity : page.getList()) {
            FormDataPageVO.Row row = new FormDataPageVO.Row();
            row.setId(entity.getId());
            row.setFormTemplateId(entity.getFormTemplateId());
            row.setFormVersionId(entity.getFormVersionId());
            row.setFormVersion(entity.getFormVersion());
            row.setDataVersionId(entity.getDataVersionId());
            row.setDataVerNo(entity.getDataVerNo());
            row.setApprovalStatus(entity.getApprovalStatus());
            row.setApprovalRemark(entity.getApprovalRemark());
            row.setCreateBy(entity.getCreator());
            row.setCreateTime(entity.getCreateTime());

            Map<String, Object> data = parseJson(entity.getDataJson());
            row.setData(data);
            // 文案：优先用该行当前版本快照里冻结的 labels（与数据同刻生成，字典改名也能还原当时文案）
            FormDataVersionDO snapshot = entity.getDataVersionId() == null
                    ? null : snapshots.get(entity.getDataVersionId());
            Map<String, String> labels = snapshot == null
                    ? new LinkedHashMap<>() : parseLabels(snapshot.getLabelsJson());
            if (labels.isEmpty()) {
                labels = resolveLabels(schemaFields, data, dictCache);
            }
            row.setLabels(labels);
            rows.add(row);
        }
        fillCreatorNames(rows);
        vo.setRows(rows);
        return vo;
    }

    @Override
    public FormDataDetailVO getData(String templateCodeOrId, Long dataId) {
        FormDataDO entity = getDataEntity(templateCodeOrId, dataId);
        // 详情所属模板以行自身为准，取不到再回退入参
        FormTemplateDO template = entity.getFormTemplateId() == null
                ? tryResolveTemplate(templateCodeOrId)
                : formTemplateMapper.selectById(entity.getFormTemplateId());
        if (template != null) {
            requireView(template);
        }

        FormTemplateVersionDO published = template == null ? null : findPublishedVersion(template);
        List<SchemaField> schemaFields = template == null
                ? Collections.emptyList() : schemaFieldsOf(template, published);

        FormDataDetailVO vo = new FormDataDetailVO();
        vo.setId(entity.getId());
        vo.setFormTemplateId(entity.getFormTemplateId());
        vo.setFormCode(entity.getFormCode());
        vo.setFormVersionId(entity.getFormVersionId());
        vo.setFormVersion(entity.getFormVersion());
        vo.setDataVersionId(entity.getDataVersionId());
        vo.setDataVerNo(entity.getDataVerNo());
        vo.setCurrentVersionId(published == null ? null : published.getId());
        vo.setCurrentVersion(template == null ? null : template.getCurrentVersion());
        vo.setApprovalStatus(entity.getApprovalStatus());
        vo.setApprovalRemark(entity.getApprovalRemark());
        vo.setProcessInstanceId(entity.getProcessInstanceId());
        vo.setCreateBy(entity.getCreator());
        vo.setCreateTime(entity.getCreateTime());
        vo.setUpdateBy(entity.getUpdater());
        vo.setUpdateTime(entity.getUpdateTime());

        String subjectType = template == null ? null : template.getSubjectType();
        List<SchemaField> metaFields = metaFieldsOf(subjectType);
        List<SchemaField> columns = new ArrayList<>(metaFields);
        columns.addAll(listAllDataFields(schemaFields));
        vo.setSubjectType(subjectType);
        vo.setMetaFields(metaFields);
        vo.setColumns(columns);

        // 当前生效数据版本：优先取快照（该版本当时的完整内容），回退主表
        FormDataVersionDO snapshot = entity.getDataVersionId() == null
                ? null : formDataVersionMapper.selectById(entity.getDataVersionId());
        Map<String, Object> data = parseJson(snapshot != null ? snapshot.getSnapshotJson() : entity.getDataJson());
        vo.setData(data);
        Map<String, String> labels = snapshot == null
                ? new LinkedHashMap<>() : parseLabels(snapshot.getLabelsJson());
        if (labels.isEmpty()) {
            labels = resolveLabels(schemaFields, data);
        }
        vo.setLabels(labels);
        return vo;
    }

    @Override
    public FormDataDO getDataEntity(String templateCodeOrId, Long dataId) {
        // 正常路径：模板可解析时，按「模板 + dataId」精确查询
        FormTemplateDO template = tryResolveTemplate(templateCodeOrId);
        if (template != null) {
            FormDataDO data = formDataMapper.selectByTemplateAndId(template.getId(), dataId);
            if (data != null) {
                return data;
            }
        }
        // 兜底路径：按行 id 直接取行，用行自身的 formTemplateId 反查所属模板。
        // 供 BPM 审批回显、纯 id 回显等链路使用（这些链路拿不到正确的 formTemplateId 占位）。
        FormDataDO data = formDataMapper.selectById(dataId);
        if (data != null) {
            log.debug("[getDataEntity] 按行反查模板兜底命中：dataId={}, 实际所属模板={}",
                    dataId, data.getFormTemplateId());
            // 兜底放宽了传入 templateId 的约束，仍需保证行所属模板真实存在，避免脏数据回显
            if (template == null && data.getFormTemplateId() != null
                    && formTemplateMapper.selectById(data.getFormTemplateId()) == null) {
                throw exception(ErrorCodeConstants.FORM_TEMPLATE_NOT_EXISTS);
            }
            return data;
        }
        // 均未查到：保持原有错误语义
        if (template == null) {
            throw exception(ErrorCodeConstants.FORM_TEMPLATE_NOT_EXISTS);
        }
        throw exception(ErrorCodeConstants.FORM_DATA_NOT_EXISTS);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FormDataDO addData(String templateCodeOrId, Map<String, Object> data) {
        FormTemplateDO template = resolveTemplate(templateCodeOrId);
        requireAdd(template);
        FormTemplateVersionDO published = requirePublishedVersion(template);
        // 按已发布版本的 schema 校验：字段白名单 / 必填 / 规则 / 场景前置信息，落库的是归一化后的数据
        data = formDataValidator.normalize(template, published, data, null, true);
        List<SchemaField> fields = schemaFieldsOf(template, published);

        FormDataDO entity = new FormDataDO();
        entity.setFormTemplateId(template.getId());
        entity.setFormCode(template.getCode());
        entity.setFormVersionId(published.getId());
        entity.setFormVersion(published.getVersion());
        entity.setDataJson(writeJson(data));
        entity.setDataVerNo(1);
        entity.setApprovalStatus(FormConstants.DATA_APPROVAL_SAVED);
        formDataMapper.insert(entity);

        FormDataVersionDO snapshot = insertSnapshot(entity, 1, FormConstants.DATA_CHANGE_CREATE,
                FormConstants.DATA_APPROVAL_SAVED, resolveLabels(fields, data));
        entity.setDataVersionId(snapshot.getId());
        formDataMapper.updateById(entity);
        return entity;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FormDataDO updateData(String templateCodeOrId, Long dataId, Map<String, Object> data) {
        FormTemplateDO template = resolveTemplate(templateCodeOrId);
        requireEdit(template);
        FormDataDO entity = requireData(template.getId(), dataId);
        if (!isEditable(entity.getApprovalStatus())) {
            throw exception(ErrorCodeConstants.FORM_DATA_STATUS_NOT_ALLOW);
        }
        FormTemplateVersionDO schemaVersion = resolveVersionForData(entity, template);
        Map<String, Object> existing = parseJson(entity.getDataJson());
        data = formDataValidator.normalize(template, schemaVersion, data, existing, false);
        List<SchemaField> fields = schemaFieldsOf(template, schemaVersion);

        int nextVerNo = nextVerNo(entity);
        FormDataVersionDO snapshot = insertSnapshot(entity, nextVerNo,
                FormConstants.DATA_CHANGE_UPDATE, FormConstants.DATA_APPROVAL_SAVED,
                resolveLabels(fields, data));
        applyCurrentData(entity, data, nextVerNo, snapshot.getId(), FormConstants.DATA_APPROVAL_SAVED);
        formDataMapper.updateById(entity);
        return entity;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FormDataDO changeData(String templateCodeOrId, Long dataId, Map<String, Object> data) {
        FormTemplateDO template = resolveTemplate(templateCodeOrId);
        requireEdit(template);
        FormDataDO entity = requireData(template.getId(), dataId);
        if (!FormConstants.DATA_APPROVAL_APPROVED.equals(entity.getApprovalStatus())) {
            throw exception(ErrorCodeConstants.FORM_DATA_STATUS_NOT_ALLOW);
        }
        FormTemplateVersionDO schemaVersion = resolveVersionForData(entity, template);
        Map<String, Object> existing = parseJson(entity.getDataJson());
        data = formDataValidator.normalize(template, schemaVersion, data, existing, false);
        List<SchemaField> fields = schemaFieldsOf(template, schemaVersion);

        int nextVerNo = nextVerNo(entity);
        FormDataVersionDO snapshot = insertSnapshot(entity, nextVerNo,
                FormConstants.DATA_CHANGE_CHANGE, FormConstants.DATA_APPROVAL_APPROVING,
                resolveLabels(fields, data));
        applyCurrentData(entity, data, nextVerNo, snapshot.getId(), FormConstants.DATA_APPROVAL_APPROVING);
        formDataMapper.updateById(entity);
        startApproval(template, entity, snapshot);
        return entity;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FormDataDO submitData(String templateCodeOrId, Long dataId) {
        FormTemplateDO template = resolveTemplate(templateCodeOrId);
        requireEdit(template);
        FormDataDO entity = requireData(template.getId(), dataId);
        if (!isEditable(entity.getApprovalStatus())) {
            throw exception(ErrorCodeConstants.FORM_DATA_STATUS_NOT_ALLOW);
        }
        FormDataVersionDO version = formDataVersionMapper.selectById(entity.getDataVersionId());
        if (version == null) {
            throw exception(ErrorCodeConstants.FORM_DATA_NOT_EXISTS);
        }
        startApproval(template, entity, version);
        return entity;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteData(String templateCodeOrId, Long dataId) {
        FormTemplateDO template = resolveTemplate(templateCodeOrId);
        requireDelete(template);
        FormDataDO entity = requireData(template.getId(), dataId);
        // 审批中的行不允许删除：流程还在跑，删了审批人回显会拿到空数据
        if (FormConstants.DATA_APPROVAL_APPROVING.equals(entity.getApprovalStatus())) {
            throw exception(ErrorCodeConstants.FORM_DATA_STATUS_NOT_ALLOW);
        }
        return formDataMapper.deleteById(entity.getId()) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteDataBatch(String templateCodeOrId, List<Long> dataIds) {
        if (dataIds == null || dataIds.isEmpty()) {
            return true;
        }
        FormTemplateDO template = resolveTemplate(templateCodeOrId);
        requireDelete(template);
        List<Long> validIds = new ArrayList<>();
        for (Long id : dataIds) {
            FormDataDO data = formDataMapper.selectByTemplateAndId(template.getId(), id);
            if (data != null) {
                if (FormConstants.DATA_APPROVAL_APPROVING.equals(data.getApprovalStatus())) {
                    throw exception(ErrorCodeConstants.FORM_DATA_STATUS_NOT_ALLOW);
                }
                validIds.add(id);
            }
        }
        return validIds.isEmpty() || formDataMapper.deleteBatchIds(validIds) > 0;
    }

    @Override
    public List<FormDataVersionDO> listDataVersions(Long dataId) {
        return formDataVersionMapper.selectListByDataId(dataId);
    }

    @Override
    public FormDataDiffVO diffDataVersions(Long dataId, List<Long> versionIds) {
        if (versionIds == null || versionIds.size() < FormConstants.DATA_DIFF_MIN
                || versionIds.size() > FormConstants.DATA_DIFF_MAX) {
            throw exception(ErrorCodeConstants.FORM_DATA_COMPARE_RANGE);
        }
        if (new LinkedHashSet<>(versionIds).size() != versionIds.size()) {
            throw exception(ErrorCodeConstants.FORM_DATA_COMPARE_DUPLICATE);
        }

        List<FormDataVersionDO> ordered = new ArrayList<>(versionIds.size());
        for (Long versionId : versionIds) {
            FormDataVersionDO version = formDataVersionMapper.selectByIdAndDataId(versionId, dataId);
            if (version == null) {
                throw exception(ErrorCodeConstants.FORM_VERSION_NOT_EXISTS);
            }
            ordered.add(version);
        }

        // 各版本快照解析成 Map（解析失败按空数据处理，不让整个对比接口炸掉）
        List<Map<String, Object>> snapshots = new ArrayList<>(ordered.size());
        for (FormDataVersionDO version : ordered) {
            Map<String, Object> snap = parseJson(version.getSnapshotJson());
            snapshots.add(snap);
        }

        // 字段 key 并集：以第一个版本的字段顺序为优先视角，后续版本新增的 key 追加在后
        LinkedHashSet<String> keys = new LinkedHashSet<>();
        for (Map<String, Object> snap : snapshots) {
            keys.addAll(snap.keySet());
        }

        // 字段显示名：取模板当前上线版本的设计器配置，取不到回退 key 本身
        FormTemplateDO template = ordered.get(0).getFormTemplateId() == null ? null
                : formTemplateMapper.selectById(ordered.get(0).getFormTemplateId());
        Map<String, SchemaField> labelIndex = new LinkedHashMap<>();
        if (template != null) {
            for (SchemaField f : formDataValidator.metaFieldsOf(template.getSubjectType())) {
                labelIndex.put(f.getKey(), f);
            }
        }
        FormTemplateVersionDO published = template == null ? null
                : formTemplateVersionMapper.selectPublishedByTemplateId(template.getId());
        List<SchemaField> fields = template == null ? Collections.emptyList()
                : schemaFieldsOf(template, published);
        for (SchemaField f : fields) {
            if (f != null && StrUtil.isNotBlank(f.getKey())) {
                labelIndex.put(f.getKey(), f);
            }
        }

        FormDataDiffVO vo = new FormDataDiffVO();
        for (int i = 0; i < ordered.size(); i++) {
            FormDataVersionDO version = ordered.get(i);
            FormDataDiffVO.VersionMeta meta = new FormDataDiffVO.VersionMeta();
            meta.setId(version.getId());
            meta.setVerNo(version.getVerNo());
            meta.setChangeType(version.getChangeType());
            meta.setApproveStatus(version.getApproveStatus());
            meta.setCreateBy(version.getCreator());
            meta.setCreateTime(version.getCreateTime());
            meta.setData(snapshots.get(i));
            // 展示文案优先用与快照同刻冻结的 labels_json（字典后来改名也不影响历史对比）
            Map<String, String> labels = parseLabels(version.getLabelsJson());
            meta.setLabels(labels.isEmpty() ? resolveLabels(fields, snapshots.get(i)) : labels);
            vo.getVersions().add(meta);
        }

        int diffFields = 0;
        for (String key : keys) {
            FormDataDiffVO.Row row = new FormDataDiffVO.Row();
            row.setKey(key);
            SchemaField f = labelIndex.get(key);
            row.setLabel(f == null || StrUtil.isBlank(f.getLabel()) ? key : f.getLabel());

            List<String> rawValues = new ArrayList<>(snapshots.size());
            List<String> values = new ArrayList<>(snapshots.size());
            for (int i = 0; i < snapshots.size(); i++) {
                String raw = stringify(snapshots.get(i).get(key));
                rawValues.add(raw);
                // 字典 / 内联选项字段展示翻译后的文案；查不到回退存储值
                values.add(vo.getVersions().get(i).getLabels().getOrDefault(key, raw));
            }
            row.setValues(values);
            // changed 仍按原始存储值比较：文案只是展示层，避免「一侧查到文案、一侧回退原值」造成假差异
            row.setChanged(hasDifference(rawValues));
            if (Boolean.TRUE.equals(row.getChanged())) {
                diffFields++;
            }
            vo.getRows().add(row);
        }
        vo.setTotalFields(vo.getRows().size());
        vo.setDiffFields(diffFields);
        return vo;
    }

    @Override
    public FormDataCompareVO compareDataRows(String templateCodeOrId, List<Long> dataIds) {
        if (dataIds == null || dataIds.isEmpty()) {
            throw exception(ErrorCodeConstants.FORM_DATA_COMPARE_RANGE);
        }
        if (dataIds.size() < FormConstants.DATA_DIFF_MIN || dataIds.size() > FormConstants.DATA_DIFF_MAX) {
            throw exception(ErrorCodeConstants.FORM_DATA_COMPARE_RANGE);
        }
        if (new LinkedHashSet<>(dataIds).size() != dataIds.size()) {
            throw exception(ErrorCodeConstants.FORM_DATA_COMPARE_DUPLICATE);
        }

        FormTemplateDO template = resolveTemplate(templateCodeOrId);
        // 按勾选顺序取行：同时校验「行属于本模板」，跨模板的数据行直接拒绝
        List<FormDataDO> entities = new ArrayList<>(dataIds.size());
        for (Long dataId : dataIds) {
            FormDataDO data = formDataMapper.selectByTemplateAndId(template.getId(), dataId);
            if (data == null) {
                throw exception(ErrorCodeConstants.FORM_DATA_NOT_BELONG_TEMPLATE);
            }
            entities.add(data);
        }

        FormTemplateVersionDO published = formTemplateVersionMapper.selectPublishedByTemplateId(template.getId());
        List<SchemaField> fields = schemaFieldsOf(template, published);

        // 对比范围是「全部数据字段」（含未进列表的）：只比 inList 字段会漏掉差异
        List<SchemaField> metaFields = formDataValidator.metaFieldsOf(template.getSubjectType());
        List<SchemaField> columns = new ArrayList<>(metaFields);
        columns.addAll(fields);
        Map<String, SchemaField> fieldIndex = new LinkedHashMap<>();
        for (SchemaField f : columns) {
            if (f != null && StrUtil.isNotBlank(f.getKey())) {
                fieldIndex.put(f.getKey(), f);
            }
        }

        // 各行内容取「当前生效版本快照」：快照缺失时回退主表 data_json
        List<Map<String, Object>> datas = new ArrayList<>(entities.size());
        List<Map<String, String>> displayLabels = new ArrayList<>(entities.size());
        Map<String, Map<String, String>> dictCache = new LinkedHashMap<>();
        for (FormDataDO entity : entities) {
            FormDataVersionDO snap = entity.getDataVersionId() == null ? null
                    : formDataVersionMapper.selectById(entity.getDataVersionId());
            Map<String, Object> data = snap != null
                    ? parseJson(snap.getSnapshotJson())
                    : parseJson(entity.getDataJson());
            datas.add(data);
            // 展示文案优先用冻结的 labels_json，存量快照没有时按当前列定义现算
            Map<String, String> labels = snap == null ? new LinkedHashMap<>()
                    : parseLabels(snap.getLabelsJson());
            if (labels.isEmpty()) {
                labels = resolveLabels(fields, data, dictCache);
            }
            displayLabels.add(labels);
        }

        FormDataCompareVO vo = new FormDataCompareVO();
        vo.setFormTemplateId(template.getId());
        vo.setFormCode(template.getCode());
        vo.setCurrentVersionId(published == null ? null : published.getId());
        vo.setCurrentVersion(template.getCurrentVersion());
        vo.setSubjectType(template.getSubjectType());
        vo.setMetaFields(metaFields);
        vo.setColumns(columns);

        for (int i = 0; i < entities.size(); i++) {
            FormDataDO entity = entities.get(i);
            FormDataCompareVO.DataMeta meta = new FormDataCompareVO.DataMeta();
            meta.setIndex(i + 1);
            meta.setId(entity.getId());
            meta.setDataVersionId(entity.getDataVersionId());
            meta.setDataVerNo(entity.getDataVerNo());
            meta.setFormVersion(entity.getFormVersion());
            meta.setApprovalStatus(entity.getApprovalStatus());
            meta.setCreateBy(entity.getCreator());
            meta.setCreateTime(entity.getCreateTime());
            for (SchemaField f : metaFields) {
                meta.getMeta().put(f.getKey(), datas.get(i).get(f.getKey()));
            }
            // 列头默认用「场景名称」区分，取不到再用「数据 #序号」
            String sceneName = stringify(datas.get(i).get(FormConstants.META_SCENE_NAME));
            meta.setTitle(StrUtil.isBlank(sceneName) ? "数据 #" + (i + 1) : StrUtil.trim(sceneName));
            vo.getDatas().add(meta);
        }

        // 字段 key 顺序：先按列定义，再补各行数据里「已从设计器删掉但历史行仍留着」的键
        LinkedHashSet<String> keys = new LinkedHashSet<>(fieldIndex.keySet());
        for (Map<String, Object> data : datas) {
            keys.addAll(data.keySet());
        }

        int diffFields = 0;
        for (String key : keys) {
            FormDataCompareVO.Row row = new FormDataCompareVO.Row();
            row.setKey(key);
            SchemaField f = fieldIndex.get(key);
            row.setLabel(f == null || StrUtil.isBlank(f.getLabel()) ? key : f.getLabel());
            row.setGroup(groupOf(f));
            row.setMeta(key.startsWith(FormConstants.META_KEY_PREFIX));

            List<String> rawValues = new ArrayList<>(datas.size());
            List<String> values = new ArrayList<>(datas.size());
            for (int i = 0; i < datas.size(); i++) {
                String raw = stringify(datas.get(i).get(key));
                rawValues.add(raw);
                values.add(displayLabels.get(i).getOrDefault(key, raw));
            }
            row.setValues(values);
            // changed / 标红都按原始存储值判断
            row.setChanged(hasDifference(rawValues));
            row.setDiffFlags(minorityFlags(rawValues));
            if (Boolean.TRUE.equals(row.getChanged())) {
                diffFields++;
            }
            vo.getRows().add(row);
        }
        vo.setTotalFields(vo.getRows().size());
        vo.setDiffFields(diffFields);
        log.info("[compareDataRows] 表单数据对比：templateCode={}, 对比 {} 行，字段 {} 个，差异 {} 个",
                template.getCode(), entities.size(), vo.getTotalFields(), diffFields);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onProcessResult(String processInstanceId, String businessKey, Integer status,
                                String reason, String approverId) {
        if (StrUtil.isBlank(businessKey) || !businessKey.startsWith(FormConstants.BUSINESS_KEY_PREFIX_DATA)) {
            return;
        }
        Long dataId;
        try {
            dataId = Long.valueOf(businessKey.substring(FormConstants.BUSINESS_KEY_PREFIX_DATA.length()));
        } catch (NumberFormatException ex) {
            return;
        }
        FormDataDO data = formDataMapper.selectById(dataId);
        if (data == null || !Objects.equals(processInstanceId, data.getProcessInstanceId())) {
            return;
        }
        String newStatus;
        String remark;
        if (FormConstants.BPM_STATUS_APPROVE.equals(status)) {
            newStatus = FormConstants.DATA_APPROVAL_APPROVED;
            remark = "";
        } else if (FormConstants.BPM_STATUS_REJECT.equals(status)) {
            newStatus = FormConstants.DATA_APPROVAL_REJECTED;
            remark = StrUtil.blankToDefault(reason, "审批不通过");
        } else if (FormConstants.BPM_STATUS_CANCEL.equals(status)) {
            newStatus = FormConstants.DATA_APPROVAL_SAVED;
            remark = StrUtil.blankToDefault(reason, "流程已取消");
        } else {
            return;
        }
        data.setApprovalStatus(newStatus);
        data.setApprovalRemark(StrUtil.emptyToNull(remark));
        formDataMapper.updateById(data);

        FormDataVersionDO version = formDataVersionMapper.selectById(data.getDataVersionId());
        if (version != null) {
            version.setApproveStatus(newStatus);
            version.setApprovalRemark(StrUtil.emptyToNull(remark));
            version.setApproveBy(approverId);
            version.setApproveTime(LocalDateTime.now());
            formDataVersionMapper.updateById(version);
        }
    }

    /**
     * 尝试解析模板，解析不到返回 null（不抛异常）。
     * 供 {@link #getData(String, Long)} 的按行反查兜底链路使用。
     */
    // ==================================================================
    //  权限（对齐 dtps：模板 × 角色矩阵，无记录即放开）
    // ==================================================================

    private void requireView(FormTemplateDO template) {
        if (!permissionHelper.resolve(template.getId()).view()) {
            throw exception(ErrorCodeConstants.FORM_TEMPLATE_NO_VIEW_PERMISSION);
        }
    }

    private void requireAdd(FormTemplateDO template) {
        if (!permissionHelper.resolve(template.getId()).add()) {
            throw exception(ErrorCodeConstants.FORM_TEMPLATE_NO_ADD_PERMISSION);
        }
    }

    private void requireEdit(FormTemplateDO template) {
        if (!permissionHelper.resolve(template.getId()).edit()) {
            throw exception(ErrorCodeConstants.FORM_TEMPLATE_NO_EDIT_PERMISSION);
        }
    }

    private void requireDelete(FormTemplateDO template) {
        if (!permissionHelper.resolve(template.getId()).delete()) {
            throw exception(ErrorCodeConstants.FORM_TEMPLATE_NO_DELETE_PERMISSION);
        }
    }

    // ==================================================================
    //  列定义 / 前置信息
    // ==================================================================

    /**
     * 取模板当前的上线版本：优先按 {@code current_version_id} 直查主键，
     * 存量未回填时回退按 {@code status = PUBLISHED} 扫表。
     */
    private FormTemplateVersionDO findPublishedVersion(FormTemplateDO template) {
        if (template == null) {
            return null;
        }
        if (template.getCurrentVersionId() != null) {
            FormTemplateVersionDO byId = formTemplateVersionMapper.selectById(template.getCurrentVersionId());
            if (byId != null && template.getId().equals(byId.getTemplateId())) {
                return byId;
            }
            log.warn("[findPublishedVersion] 模板 {} 的 currentVersionId={} 指向的版本不存在或不属于该模板，回退按状态查询",
                    template.getId(), template.getCurrentVersionId());
        }
        return formTemplateVersionMapper.selectPublishedByTemplateId(template.getId());
    }

    /** 本课题类型对应的前置字段定义（场景库课题 5 项；通用返回空列表） */
    private List<SchemaField> metaFieldsOf(String subjectType) {
        if (!FormConstants.SUBJECT_TYPE_SCENE.equals(subjectType)) {
            return Collections.emptyList();
        }
        List<SchemaField> list = new ArrayList<>(FormConstants.SCENE_META_LABELS.size());
        FormConstants.SCENE_META_LABELS.forEach((key, label) -> {
            SchemaField f = new SchemaField();
            f.setKey(key);
            f.setLabel(label);
            f.setType("input");
            f.setRequired(true);
            f.setInList(true);
            Map<String, Object> props = new LinkedHashMap<>();
            props.put("maxlen", FormConstants.META_FIELD_MAX_LEN);
            props.put("group", FormConstants.META_GROUP_LABEL);
            f.setProps(props);
            list.add(f);
        });
        return list;
    }

    /** 列表页动态列：inList=true 且非布局控件，顺序即设计器里的字段顺序 */
    private List<SchemaField> listColumns(List<SchemaField> fields) {
        List<SchemaField> columns = new ArrayList<>();
        if (fields == null) {
            return columns;
        }
        for (SchemaField f : fields) {
            if (f == null || StrUtil.isBlank(f.getKey())) {
                continue;
            }
            if (FormConstants.WIDGET_DIVIDER.equals(f.getType()) || FormConstants.WIDGET_DESC.equals(f.getType())) {
                continue;
            }
            if (Boolean.TRUE.equals(f.getInList()) && !Boolean.TRUE.equals(f.getDisabled())) {
                columns.add(f);
            }
        }
        return columns;
    }

    /** 详情表单字段：全部数据字段（含未进列表的） */
    private List<SchemaField> listAllDataFields(List<SchemaField> fields) {
        List<SchemaField> result = new ArrayList<>();
        if (fields == null) {
            return result;
        }
        for (SchemaField f : fields) {
            if (f != null && StrUtil.isNotBlank(f.getKey())
                    && !FormConstants.WIDGET_DIVIDER.equals(f.getType())
                    && !FormConstants.WIDGET_DESC.equals(f.getType())) {
                result.add(f);
            }
        }
        return result;
    }

    /** 一次 in 查询取整页的数据版本快照，避免逐行查库 */
    private Map<Long, FormDataVersionDO> loadSnapshots(List<FormDataDO> entities) {
        Map<Long, FormDataVersionDO> map = new LinkedHashMap<>();
        if (entities == null || entities.isEmpty()) {
            return map;
        }
        List<Long> ids = entities.stream()
                .map(FormDataDO::getDataVersionId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return map;
        }
        for (FormDataVersionDO version : formDataVersionMapper.selectBatchIds(ids)) {
            map.put(version.getId(), version);
        }
        return map;
    }

    /** 把列表行里的 createBy（用户 id）整页一次批量翻成姓名 */
    private void fillCreatorNames(List<FormDataPageVO.Row> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<Long> ids = new ArrayList<>();
        for (FormDataPageVO.Row row : rows) {
            Long id = toUserId(row.getCreateBy());
            if (id != null) {
                ids.add(id);
            }
        }
        if (ids.isEmpty()) {
            return;
        }
        try {
            Map<Long, String> names = adminUserApi.getUserList(ids).stream()
                    .filter(u -> u != null && StrUtil.isNotBlank(u.getNickname()))
                    .collect(Collectors.toMap(AdminUserRespDTO::getId, AdminUserRespDTO::getNickname, (a, b) -> a));
            for (FormDataPageVO.Row row : rows) {
                Long id = toUserId(row.getCreateBy());
                if (id != null && names.containsKey(id)) {
                    row.setCreateBy(names.get(id));
                }
            }
        } catch (Exception e) {
            // 姓名只是展示增强，取不到就保留用户 id，不能因此让列表失败
            log.warn("[fillCreatorNames] 用户姓名解析失败，保留用户 id 展示：{}", e.getMessage());
        }
    }

    private static Long toUserId(String creator) {
        if (StrUtil.isBlank(creator) || !StrUtil.isNumeric(creator)) {
            return null;
        }
        try {
            return Long.valueOf(creator);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private FormTemplateDO tryResolveTemplate(String templateCodeOrId) {
        if (StrUtil.isBlank(templateCodeOrId)) {
            return null;
        }
        if (StrUtil.isNumeric(templateCodeOrId)) {
            return formTemplateMapper.selectById(Long.valueOf(templateCodeOrId));
        }
        return formTemplateMapper.selectByCode(templateCodeOrId);
    }

    private FormTemplateDO resolveTemplate(String templateCodeOrId) {
        FormTemplateDO template = tryResolveTemplate(templateCodeOrId);
        if (template == null) {
            throw exception(ErrorCodeConstants.FORM_TEMPLATE_NOT_EXISTS);
        }
        return template;
    }

    private FormTemplateVersionDO requirePublishedVersion(FormTemplateDO template) {
        FormTemplateVersionDO published = formTemplateVersionMapper.selectPublishedByTemplateId(template.getId());
        if (published == null) {
            throw exception(ErrorCodeConstants.FORM_TEMPLATE_NO_PUBLISHED_VERSION);
        }
        return published;
    }

    /** 解析字段定义：优先用版本冻结的 schema，退回模板当前 conf/fields */
    private List<SchemaField> schemaFieldsOf(FormTemplateDO template, FormTemplateVersionDO version) {
        if (version != null && StrUtil.isNotBlank(version.getConf())) {
            return formSchemaConverter.toFields(version.getConf(), version.getFields());
        }
        if (template == null) {
            return Collections.emptyList();
        }
        return formSchemaConverter.toFields(template.getConf(), template.getFields());
    }

    /**
     * 为历史数据行挑选校验用的 schema 版本：
     * 优先用数据行创建/上次修改时绑定的版本（保证老行按当时的字段定义校验），
     * 版本已被删除时退回模板当前发布版本。
     */
    private FormTemplateVersionDO resolveVersionForData(FormDataDO data, FormTemplateDO template) {
        if (data.getFormVersionId() != null) {
            FormTemplateVersionDO version = formTemplateVersionMapper.selectById(data.getFormVersionId());
            if (version != null) {
                return version;
            }
        }
        return requirePublishedVersion(template);
    }

    private FormDataDO requireData(Long templateId, Long dataId) {
        FormDataDO data = formDataMapper.selectByTemplateAndId(templateId, dataId);
        if (data == null) {
            throw exception(ErrorCodeConstants.FORM_DATA_NOT_EXISTS);
        }
        return data;
    }

    private static boolean isEditable(String status) {
        return status == null || FormConstants.DATA_APPROVAL_SAVED.equals(status)
                || FormConstants.DATA_APPROVAL_REJECTED.equals(status);
    }

    private static int nextVerNo(FormDataDO data) {
        return data.getDataVerNo() == null ? 1 : data.getDataVerNo() + 1;
    }

    private FormDataVersionDO insertSnapshot(FormDataDO data, int verNo, String changeType, String approveStatus,
                                             Map<String, String> labels) {
        FormDataVersionDO version = new FormDataVersionDO();
        version.setDataId(data.getId());
        version.setFormTemplateId(data.getFormTemplateId());
        version.setFormCode(data.getFormCode());
        version.setVerNo(verNo);
        version.setChangeType(changeType);
        version.setSnapshotJson(data.getDataJson());
        // 与快照同刻冻结展示文案：字典后续改名不影响历史对比
        version.setLabelsJson(writeLabels(labels));
        version.setApproveStatus(approveStatus);
        if (FormConstants.DATA_APPROVAL_APPROVING.equals(approveStatus)) {
            version.setProcessInstanceId(data.getProcessInstanceId());
            version.setSubmitBy(currentUserId() == null ? null : String.valueOf(currentUserId()));
            version.setSubmitTime(LocalDateTime.now());
        }
        formDataVersionMapper.insert(version);
        return version;
    }

    private void applyCurrentData(FormDataDO entity, Map<String, Object> data, int verNo, Long versionId, String status) {
        entity.setDataJson(writeJson(data));
        entity.setDataVerNo(verNo);
        entity.setDataVersionId(versionId);
        entity.setApprovalStatus(status);
    }

    private void startApproval(FormTemplateDO template, FormDataDO data, FormDataVersionDO version) {
        String key = StrUtil.isNotBlank(template.getProcessDefinitionKey())
                ? template.getProcessDefinitionKey() : processDefinitionKey;
        Long userId = currentUserId();
        if (userId == null) {
            throw new IllegalStateException("当前未登录，无法发起审批");
        }

        BpmProcessInstanceCreateReqDTO reqDTO = new BpmProcessInstanceCreateReqDTO();
        reqDTO.setProcessDefinitionKey(key);
        reqDTO.setBusinessKey(FormConstants.BUSINESS_KEY_PREFIX_DATA + data.getId());
        Map<String, Object> variables = new LinkedHashMap<>();
        variables.put("formCode", data.getFormCode());
        variables.put("formTemplateId", data.getFormTemplateId());
        variables.put("dataId", data.getId());
        // 版本快照追溯 / 条件分支表达式所需：模板版本 id + 数据行版本 id
        variables.put("formVersionId", data.getFormVersionId());
        variables.put("dataVersionId", version.getId());
        reqDTO.setVariables(variables);

        String processInstanceId = bpmProcessInstanceApi.createProcessInstance(userId, reqDTO);
        data.setProcessInstanceId(processInstanceId);
        data.setApprovalStatus(FormConstants.DATA_APPROVAL_APPROVING);
        formDataMapper.updateById(data);

        version.setProcessInstanceId(processInstanceId);
        version.setApproveStatus(FormConstants.DATA_APPROVAL_APPROVING);
        version.setSubmitBy(String.valueOf(userId));
        version.setSubmitTime(LocalDateTime.now());
        formDataVersionMapper.updateById(version);
    }

    private static Long currentUserId() {
        return SecurityFrameworkUtils.getLoginUserId();
    }

    /**
     * 计算某份数据在给定字段定义下的「值 → 展示文案」映射。
     *
     * <p>规则与 dtps 一致：内联选项先铺一层，字典引用再覆盖 / 补齐；多值用「、」连接；
     * 取不到文案时回退原始存储值。字典查询失败只告警不抛错 —— 文案是增强信息，不能阻断录入。
     */
    private Map<String, String> resolveLabels(List<SchemaField> fields, Map<String, Object> data) {
        return resolveLabels(fields, data, new LinkedHashMap<>());
    }

    private Map<String, String> resolveLabels(List<SchemaField> fields, Map<String, Object> data,
                                              Map<String, Map<String, String>> dictCache) {
        Map<String, String> labels = new LinkedHashMap<>();
        if (fields == null || fields.isEmpty() || data == null || data.isEmpty()) {
            return labels;
        }
        for (SchemaField f : fields) {
            if (f == null || StrUtil.isBlank(f.getKey()) || !data.containsKey(f.getKey())) {
                continue;
            }
            // 值 → 文案：内联选项先铺一层，字典引用再覆盖 / 补齐
            Map<String, String> valueToLabel = new LinkedHashMap<>();
            if (f.getOptions() != null) {
                for (SchemaField.Option opt : f.getOptions()) {
                    if (opt != null && StrUtil.isNotBlank(opt.getValue())) {
                        valueToLabel.put(opt.getValue(), StrUtil.blankToDefault(opt.getLabel(), opt.getValue()));
                    }
                }
            }
            if (StrUtil.isNotBlank(f.getDictCode())) {
                valueToLabel.putAll(dictCache.computeIfAbsent(f.getDictCode(), this::loadDictLabels));
            }
            if (valueToLabel.isEmpty()) {
                continue;
            }
            Object value = data.get(f.getKey());
            List<String> texts = new ArrayList<>();
            if (value instanceof Collection<?> coll) {
                for (Object v : coll) {
                    if (v == null) {
                        continue;
                    }
                    String raw = String.valueOf(v);
                    texts.add(valueToLabel.getOrDefault(raw, raw));
                }
            } else {
                String raw = String.valueOf(value);
                texts.add(valueToLabel.getOrDefault(raw, raw));
            }
            if (!texts.isEmpty()) {
                labels.put(f.getKey(), String.join("、", texts));
            }
        }
        return labels;
    }

    /** 取某字典的 value → label 映射；异常降级为空 */
    private Map<String, String> loadDictLabels(String dictCode) {
        Map<String, String> mapping = new LinkedHashMap<>();
        try {
            var items = dictDataApi.getDictDataList(dictCode);
            if (items != null) {
                for (var item : items) {
                    if (item != null && StrUtil.isNotBlank(item.getValue())) {
                        mapping.put(item.getValue(), StrUtil.blankToDefault(item.getLabel(), item.getValue()));
                    }
                }
            }
        } catch (Exception e) {
            log.warn("[loadDictLabels] 字典 {} 文案解析失败，回退原始值", dictCode, e);
        }
        return mapping;
    }

    private String writeLabels(Map<String, String> labels) {
        if (labels == null || labels.isEmpty()) {
            return "{}";
        }
        return JsonUtils.toJsonString(labels);
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> parseLabels(String json) {
        Map<String, String> result = new LinkedHashMap<>();
        if (StrUtil.isBlank(json)) {
            return result;
        }
        try {
            Map<String, Object> raw = JsonUtils.parseMap(json);
            if (raw != null) {
                raw.forEach((k, v) -> result.put(k, v == null ? "" : String.valueOf(v)));
            }
        } catch (Exception e) {
            log.warn("[parseLabels] labels_json 解析失败，按空处理：{}", StrUtil.maxLength(json, 120));
        }
        return result;
    }

    /** 值转字符串：集合 / Map 用 JSON，其余用 String.valueOf */
    private static String stringify(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Collection<?> || value instanceof Map<?, ?>) {
            return JsonUtils.toJsonString(value);
        }
        return String.valueOf(value);
    }

    /** 任一版本的值与其他版本不同即为 changed */
    private static boolean hasDifference(List<String> values) {
        if (values == null || values.size() < 2) {
            return false;
        }
        String first = values.get(0);
        for (int i = 1; i < values.size(); i++) {
            if (!Objects.equals(first, values.get(i))) {
                return true;
            }
        }
        return false;
    }

    /**
     * 逐格差异标记（多数表决）：与「出现最多的取值」不同即为少数派、需要标红。
     * <ul>
     *   <li>全部相同 → 全 false；</li>
     *   <li>3 行里 2 行相同 → 只标红那 1 行；</li>
     *   <li>各行全不相同 → 全部标红（没有基准）。</li>
     * </ul>
     */
    private static List<Boolean> minorityFlags(List<String> values) {
        List<Boolean> flags = new ArrayList<>(values == null ? 0 : values.size());
        if (values == null || values.isEmpty()) {
            return flags;
        }
        Map<String, Integer> counter = new LinkedHashMap<>();
        for (String v : values) {
            counter.merge(v, 1, Integer::sum);
        }
        int max = Collections.max(counter.values());
        if (max == 1) {
            for (int i = 0; i < values.size(); i++) {
                flags.add(true);
            }
            return flags;
        }
        for (String v : values) {
            flags.add(counter.get(v) < max);
        }
        return flags;
    }

    /** 字段分组名：前置信息的 props.group 就是「场景信息」 */
    private static String groupOf(SchemaField f) {
        if (f == null || f.getProps() == null) {
            return null;
        }
        Object group = f.getProps().get("group");
        return group == null ? null : StrUtil.trimToNull(String.valueOf(group));
    }

    private String writeJson(Map<String, Object> data) {
        return JsonUtils.toJsonString(data == null ? Collections.emptyMap() : data);
    }

    private Map<String, Object> parseJson(String json) {
        if (StrUtil.isBlank(json)) {
            return new LinkedHashMap<>();
        }
        Map<String, Object> result = JsonUtils.parseMap(json);
        return result == null ? new LinkedHashMap<>() : result;
    }
}
