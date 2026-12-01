package cn.iocoder.yudao.module.form.service.template;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Assert;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.form.controller.admin.template.vo.*;
import cn.iocoder.yudao.module.form.dal.dataobject.template.FormTemplateDO;
import cn.iocoder.yudao.module.form.dal.dataobject.template.FormTemplatePermissionDO;
import cn.iocoder.yudao.module.form.dal.dataobject.version.FormTemplateVersionDO;
import cn.iocoder.yudao.module.form.dal.mysql.template.FormTemplateMapper;
import cn.iocoder.yudao.module.form.dal.mysql.template.FormTemplatePermissionMapper;
import cn.iocoder.yudao.module.form.dal.mysql.version.FormTemplateVersionMapper;
import cn.iocoder.yudao.module.form.enums.ErrorCodeConstants;
import cn.iocoder.yudao.module.form.enums.FormConstants;
import cn.iocoder.yudao.module.form.framework.permission.FormTemplateActionFlags;
import cn.iocoder.yudao.module.form.framework.permission.FormTemplatePermissionHelper;
import cn.iocoder.yudao.module.form.framework.schema.FormSchemaConverter;
import cn.iocoder.yudao.module.form.framework.schema.SchemaField;
import cn.iocoder.yudao.module.form.framework.util.UrlProbeUtil;
import cn.iocoder.yudao.module.form.service.version.FormTemplateVersionService;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

/**
 * 管理后台 - 表单模板 Service 实现类
 *
 * @author 芋道源码
 */
@Slf4j
@Service
public class FormTemplateServiceImpl implements FormTemplateService {

    /** 控件类型 → 中文名（版本对比描述用，与 dtps 控件面板一一对应） */
    private static final Map<String, String> WIDGET_LABELS;

    static {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("input", "单行文本");
        m.put("textarea", "多行文本");
        m.put("number", "数字");
        m.put("select", "下拉单选");
        m.put("mselect", "下拉多选");
        m.put("radio", "单选组");
        m.put("checkbox", "多选组");
        m.put("switch", "开关");
        m.put("date", "日期");
        m.put("time", "时间");
        m.put("user", "人员选择");
        m.put("dept", "部门选择");
        m.put("upload", "附件上传");
        m.put("image", "图片上传");
        m.put("calc", "计算字段");
        m.put(FormConstants.WIDGET_DIVIDER, "分割线");
        m.put(FormConstants.WIDGET_DESC, "说明文字");
        WIDGET_LABELS = Collections.unmodifiableMap(m);
    }

    @Resource
    private FormTemplateMapper formTemplateMapper;
    @Resource
    private FormTemplateVersionMapper formTemplateVersionMapper;
    @Resource
    private FormTemplatePermissionMapper formTemplatePermissionMapper;
    @Resource
    private FormTemplatePermissionHelper permissionHelper;
    @Resource
    private FormTemplateVersionService formTemplateVersionService;
    @Resource
    private FormSchemaConverter formSchemaConverter;
    @Resource
    private AdminUserApi adminUserApi;

    /** 模板编码规则：字母 / 数字 / 下划线，1-30 位（与 dtps 完全一致） */
    private static final String CODE_PATTERN = "^[A-Za-z0-9_]{1,30}$";

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createTemplate(FormTemplateSaveReqVO createReqVO) {
        // 前端模板编码为只读，新增时留空；由后端按 cjkmb_yyyyMMddHHmmss 自动生成
        String code = createReqVO.getCode();
        if (code == null || code.trim().isEmpty()) {
            code = generateTemplateCode();
            createReqVO.setCode(code);
        }

        // 校验 code 唯一
        validateCodeUnique(code, null);

        // 校验 code 格式
        validateCodeFormat(code);

        // 插入表单模板
        FormTemplateDO formTemplate = BeanUtils.toBean(createReqVO, FormTemplateDO.class);
        formTemplateMapper.insert(formTemplate);

        // 创建初始版本
        formTemplateVersionService.createVersion(formTemplate.getId(), "初始版本");

        return formTemplate.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTemplate(FormTemplateSaveReqVO updateReqVO) {
        // 校验是否存在
        FormTemplateDO formTemplate = validateFormTemplateExists(updateReqVO.getId());

        // 校验 code 唯一
        validateCodeUnique(updateReqVO.getCode(), updateReqVO.getId());

        // 校验 code 格式
        validateCodeFormat(updateReqVO.getCode());

        // 校验不允许修改 code
        Assert.isTrue(formTemplate.getCode().equals(updateReqVO.getCode()),
            () -> exception(ErrorCodeConstants.FORM_TEMPLATE_CODE_CANNOT_UPDATE));

        // 只覆盖非空字段：避免前端「只提交局部字段」时把 conf / fields / perms 等悄悄清空
        applyNonNull(updateReqVO, formTemplate);
        formTemplateMapper.updateById(formTemplate);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTemplate(Long id) {
        // 校验是否存在
        validateFormTemplateExists(id);
        // 级联清理版本与权限：三张表属同一聚合，留着孤儿记录会让「版本数」「权限」出现幽灵数据
        formTemplateVersionMapper.delete(new LambdaQueryWrapperX<FormTemplateVersionDO>()
                .eq(FormTemplateVersionDO::getTemplateId, id));
        formTemplatePermissionMapper.deleteByTemplateId(id);
        formTemplateMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTemplateList(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        formTemplateVersionMapper.delete(new LambdaQueryWrapperX<FormTemplateVersionDO>()
                .in(FormTemplateVersionDO::getTemplateId, ids));
        formTemplatePermissionMapper.deleteByTemplateIds(ids);
        formTemplateMapper.deleteBatchIds(ids);
    }

    @Override
    public FormTemplateDO getTemplate(Long id) {
        return formTemplateMapper.selectById(id);
    }

    @Override
    public FormTemplateDO getTemplateByCode(String code) {
        return formTemplateMapper.selectByCode(code);
    }

    @Override
    public FormTemplateRespVO getTemplateVO(Long id) {
        FormTemplateDO tpl = formTemplateMapper.selectById(id);
        return toRespVO(tpl);
    }

    @Override
    public FormTemplateRespVO getTemplateVOByCode(String code) {
        FormTemplateDO tpl = formTemplateMapper.selectByCode(code);
        return toRespVO(tpl);
    }

    @Override
    public PageResult<FormTemplateListVO> getTemplatePage(FormTemplatePageReqVO pageReqVO) {
        LambdaQueryWrapperX<FormTemplateDO> wrapper = new LambdaQueryWrapperX<FormTemplateDO>()
            .likeIfPresent(FormTemplateDO::getCode, pageReqVO.getCode())
            .likeIfPresent(FormTemplateDO::getName, pageReqVO.getName())
            .eqIfPresent(FormTemplateDO::getStatus, pageReqVO.getStatus())
            .eqIfPresent(FormTemplateDO::getSubjectType, pageReqVO.getSubjectType())
            .eqIfPresent(FormTemplateDO::getCategory, pageReqVO.getCategory());
        // 「无查看权限的角色在列表页不可见」——过滤下推到 SQL，保证 total 与分页准确
        permissionHelper.applyViewFilter(wrapper, "form_template.id");

        PageResult<FormTemplateDO> page = formTemplateMapper.selectPage(pageReqVO, wrapper);
        List<FormTemplateDO> records = page.getList();
        if (CollUtil.isEmpty(records)) {
            return PageResult.empty(page.getTotal());
        }

        List<Long> ids = records.stream().map(FormTemplateDO::getId).collect(Collectors.toList());
        // ① 版本数：一次取全，避免 N+1
        List<FormTemplateVersionDO> versions = formTemplateVersionMapper.selectList(
                new LambdaQueryWrapperX<FormTemplateVersionDO>()
                        .in(FormTemplateVersionDO::getTemplateId, ids)
                        .select(FormTemplateVersionDO::getTemplateId));
        Map<Long, Long> versionCount = versions.stream()
                .collect(Collectors.groupingBy(FormTemplateVersionDO::getTemplateId, Collectors.counting()));
        // ② 权限：一次取全，再按当前用户角色求并集
        Map<Long, List<FormTemplatePermissionDO>> permByTpl = formTemplatePermissionMapper
                .selectListByTemplateIds(ids).stream()
                .collect(Collectors.groupingBy(FormTemplatePermissionDO::getTemplateId));
        Set<String> roleCodes = permissionHelper.currentRoleCodes();

        List<FormTemplateListVO> rows = new ArrayList<>(records.size());
        for (FormTemplateDO tpl : records) {
            FormTemplateListVO vo = BeanUtils.toBean(tpl, FormTemplateListVO.class);
            vo.setVersionCount(versionCount.getOrDefault(tpl.getId(), 0L));
            vo.setFieldCount(countDataFields(tpl));
            FormTemplateActionFlags flags = permissionHelper.resolve(permByTpl.get(tpl.getId()), roleCodes);
            vo.setCanView(flags.view());
            vo.setCanAdd(flags.add());
            vo.setCanEdit(flags.edit());
            vo.setCanDelete(flags.delete());
            rows.add(vo);
        }
        // ③ 审计字段：createBy/updateBy（姓名）+ createTime/updateTime，一次批量解析，避免 N+1
        fillAuditFields(rows, records);
        return new PageResult<>(rows, page.getTotal());
    }

    @Override
    public List<FormTemplateDO> getTemplateList() {
        return formTemplateMapper.selectList();
    }

    @Override
    public List<FormTemplateRespVO> getTemplateVOList() {
        List<FormTemplateDO> list = formTemplateMapper.selectList();
        if (CollUtil.isEmpty(list)) {
            return Collections.emptyList();
        }
        List<FormTemplateRespVO> rows = new ArrayList<>(list.size());
        // 一次批量解析 creator/updater 姓名，避免逐条查库
        List<Long> ids = new ArrayList<>(list.size() * 2);
        for (FormTemplateDO tpl : list) {
            addUserId(ids, tpl.getCreator());
            addUserId(ids, tpl.getUpdater());
        }
        Map<Long, String> names = resolveNames(ids);
        for (FormTemplateDO tpl : list) {
            FormTemplateRespVO vo = BeanUtils.toBean(tpl, FormTemplateRespVO.class);
            vo.setCreateBy(resolveName(names, tpl.getCreator()));
            vo.setUpdateBy(resolveName(names, tpl.getUpdater()));
            rows.add(vo);
        }
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long copyTemplate(FormTemplateCopyReqVO copyReqVO) {
        // 校验源模板是否存在
        FormTemplateDO sourceTemplate = validateFormTemplateExists(copyReqVO.getId());

        // 编码：留空由后端派生（前端「复制表单」只传 id），传了就必须合规且唯一
        String code = StrUtil.trimToNull(copyReqVO.getCode());
        if (code == null) {
            code = generateCopyCode(sourceTemplate.getCode());
        }
        validateCodeFormat(code);
        validateCodeUnique(code, null);

        String name = StrUtil.trimToNull(copyReqVO.getName());
        if (name == null) {
            name = StrUtil.maxLength(sourceTemplate.getName() + "（副本）", 100);
        }

        // 插入新表单模板
        FormTemplateDO newTemplate = BeanUtils.toBean(sourceTemplate, FormTemplateDO.class);
        newTemplate.setId(null);
        newTemplate.setCode(code);
        newTemplate.setName(name);
        newTemplate.setCurrentVersion(null);
        newTemplate.setCurrentVersionId(null);
        newTemplate.setStatus(FormConstants.TEMPLATE_STATUS_DRAFT);
        // 权限矩阵不随复制带走：新模板从零走自己的授权，否则源模板的使用边界会被一并复制出去
        newTemplate.setPermsJson(null);
        // 设计器草稿取自「上线版本 → 最新版本 → 模板草稿」，复制出来打开就是源模板线上正在用的那张表单
        FormTemplateVersionDO schemaSource = resolveDesignerSchema(sourceTemplate);
        if (schemaSource != null) {
            newTemplate.setConf(schemaSource.getConf());
            newTemplate.setFields(schemaSource.getFields());
            newTemplate.setSchemaJson(schemaSource.getSchemaJson());
        }
        formTemplateMapper.insert(newTemplate);

        // 建初始版本（版本号按 V1.0 起步），conf / fields 随模板带过去
        formTemplateVersionService.createVersion(newTemplate.getId(), "复制自「" + sourceTemplate.getName() + "」");

        return newTemplate.getId();
    }

    /** 复制时的 schema 来源：上线版本 → 最新版本 → 无（沿用模板草稿） */
    private FormTemplateVersionDO resolveDesignerSchema(FormTemplateDO template) {
        if (template.getCurrentVersionId() != null) {
            FormTemplateVersionDO published = formTemplateVersionMapper.selectById(template.getCurrentVersionId());
            if (published != null) {
                return published;
            }
        }
        List<FormTemplateVersionDO> versions = formTemplateVersionMapper.selectListByTemplateId(template.getId());
        return versions.stream()
                .max((a, b) -> a.getId().compareTo(b.getId()))
                .orElse(null);
    }

    /**
     * 复制表单时派生新编码：{@code 原编码_copy}、{@code 原编码_copy2}… 直到不重复。
     *
     * <p>历史编码里可能有 {@code -}、{@code .} 等已废弃字符，先归一化为 {@code _}，
     * 再按 30 位上限截断，保证派生结果一定过得了 {@link #validateCodeFormat}。
     */
    private String generateCopyCode(String srcCode) {
        String base = StrUtil.blankToDefault(srcCode, "form").replaceAll("[^A-Za-z0-9_]", "_");
        if (base.length() > 24) {
            base = base.substring(0, 24);
        }
        String code = base + "_copy";
        int suffix = 2;
        while (formTemplateMapper.selectByCode(code) != null) {
            code = base + "_copy" + suffix++;
        }
        return code;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTemplateSchema(FormTemplateSchemaReqVO updateReqVO) {
        FormTemplateDO formTemplate = validateFormTemplateExists(updateReqVO.getId());

        // 保存前校验设计器配置：JSON 可解析、字段 key 唯一且不与 _meta 前缀冲突
        String conf = updateReqVO.getConf() != null ? updateReqVO.getConf() : updateReqVO.getSchemaJson();
        validateSchema(conf, updateReqVO.getFields());

        // 更新模板 schema（conf + fields 为主，schemaJson 兼容旧数据）
        formTemplate.setConf(updateReqVO.getConf());
        formTemplate.setFields(updateReqVO.getFields());
        formTemplate.setSchemaJson(updateReqVO.getSchemaJson());
        formTemplateMapper.updateById(formTemplate);

        // 对齐 dtps（用户约定 2026-10-19）：点一次「保存草稿」就冻结一个新版本快照，
        // 版本号沿 V1.0 / V1.1… 递增、状态 DRAFT；否则设计完去「版本管理」看不到东西，也没有可发布对象。
        // 唯一例外：空画布不建版本（空版本一旦被发布，运行态会拿到 0 字段的表单）。
        if (!formSchemaConverter.toFields(conf, updateReqVO.getFields()).isEmpty()) {
            formTemplateVersionService.createVersion(formTemplate.getId(), "保存草稿");
        } else {
            log.info("[updateTemplateSchema] 模板 {} 草稿为空，本次不生成版本快照", formTemplate.getId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTemplateAddress(FormTemplateAddressReqVO updateReqVO) {
        FormTemplateDO formTemplate = validateFormTemplateExists(updateReqVO.getId());

        // 更新模板地址
        formTemplate.setRoute(updateReqVO.getRoute());
        formTemplate.setApiAdd(updateReqVO.getApiAdd());
        formTemplate.setApiEdit(updateReqVO.getApiEdit());
        formTemplate.setApiDetail(updateReqVO.getApiDetail());
        formTemplate.setApiList(updateReqVO.getApiList());
        formTemplateMapper.updateById(formTemplate);

        // 更新草稿版本的地址快照
        String addressJson = JSONUtil.createObj()
                .set("route", updateReqVO.getRoute())
                .set("apiAdd", updateReqVO.getApiAdd())
                .set("apiEdit", updateReqVO.getApiEdit())
                .set("apiDetail", updateReqVO.getApiDetail())
                .set("apiList", updateReqVO.getApiList())
                .toString();
        formTemplateVersionService.updateVersionAddressOfDraft(updateReqVO.getId(), addressJson);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTemplatePerms(FormTemplatePermsReqVO updateReqVO) {
        FormTemplateDO formTemplate = validateFormTemplateExists(updateReqVO.getId());

        List<FormTemplatePermission> permissions;
        String json = updateReqVO.getPermsJson();
        if (StrUtil.isBlank(json)) {
            permissions = new ArrayList<>();
        } else {
            try {
                permissions = JsonUtils.parseArray(json, FormTemplatePermission.class);
            } catch (Exception e) {
                log.warn("[updateTemplatePerms] 权限矩阵解析失败：templateId={}", updateReqVO.getId(), e);
                throw exception(ErrorCodeConstants.FORM_TEMPLATE_PERM_INVALID);
            }
        }
        // 落权限表（唯一事实来源），同时把 JSON 回写模板列做兼容快照
        savePermissions(formTemplate.getId(), permissions);
        formTemplate.setPermsJson(StrUtil.isBlank(json) ? null : json);
        formTemplateMapper.updateById(formTemplate);
    }

    @Override
    public List<FormTemplatePermission> getTemplatePermissionList(Long templateId) {
        validateFormTemplateExists(templateId);
        List<FormTemplatePermissionDO> rows = formTemplatePermissionMapper.selectListByTemplateId(templateId);
        // 兼容：历史数据只存在于 form_template.perms_json 时，按 JSON 读出（不回写，读多写少）
        if (CollUtil.isEmpty(rows)) {
            return readLegacyPermsJson(templateId);
        }
        List<FormTemplatePermission> result = new ArrayList<>(rows.size());
        for (FormTemplatePermissionDO row : rows) {
            result.add(toPermissionVO(row));
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveTemplatePermissions(Long templateId, List<FormTemplatePermission> permissions) {
        validateFormTemplateExists(templateId);
        savePermissions(templateId, permissions);
    }

    @Override
    public boolean[] resolveActionFlags(Long templateId) {
        FormTemplateActionFlags flags = permissionHelper.resolve(templateId);
        return new boolean[] { flags.view(), flags.add(), flags.edit(), flags.delete() };
    }

    /**
     * 覆盖式保存权限矩阵（对齐 dtps {@code savePermissions}）。
     *
     * <p>先删后插而不是逐行 diff：前端弹窗里「取消勾选」等价于「收回权限」，
     * 逐行比对反而容易漏删，也会把历史脏行留下来。
     */
    private void savePermissions(Long templateId, List<FormTemplatePermission> permissions) {
        formTemplatePermissionMapper.deleteByTemplateId(templateId);
        if (CollUtil.isEmpty(permissions)) {
            return;
        }
        Set<String> seen = new LinkedHashSet<>();
        for (FormTemplatePermission p : permissions) {
            if (p == null || StrUtil.isBlank(p.getRoleCode())) {
                continue;
            }
            String roleCode = StrUtil.trim(p.getRoleCode());
            if (!seen.add(roleCode)) {
                throw exception(ErrorCodeConstants.FORM_TEMPLATE_PERM_DUPLICATE_ROLE, roleCode);
            }
            FormTemplatePermissionDO row = new FormTemplatePermissionDO();
            row.setTemplateId(templateId);
            row.setRoleCode(roleCode);
            row.setCanView(isTrue(p.getCanView()));
            row.setCanAdd(isTrue(p.getCanAdd()));
            row.setCanEdit(isTrue(p.getCanEdit()));
            row.setCanDelete(isTrue(p.getCanDelete()));
            formTemplatePermissionMapper.insert(row);
        }
    }

    private static boolean isTrue(Integer flag) {
        return flag != null && flag == 1;
    }

    private static FormTemplatePermission toPermissionVO(FormTemplatePermissionDO row) {
        FormTemplatePermission vo = new FormTemplatePermission();
        vo.setId(row.getId());
        vo.setTemplateId(row.getTemplateId());
        vo.setRoleCode(row.getRoleCode());
        vo.setCanView(Boolean.TRUE.equals(row.getCanView()) ? 1 : 0);
        vo.setCanAdd(Boolean.TRUE.equals(row.getCanAdd()) ? 1 : 0);
        vo.setCanEdit(Boolean.TRUE.equals(row.getCanEdit()) ? 1 : 0);
        vo.setCanDelete(Boolean.TRUE.equals(row.getCanDelete()) ? 1 : 0);
        return vo;
    }

    /** 读旧版 {@code form_template.perms_json}（升级前的存量数据） */
    private List<FormTemplatePermission> readLegacyPermsJson(Long templateId) {
        FormTemplateDO formTemplate = formTemplateMapper.selectById(templateId);
        if (formTemplate == null || StrUtil.isBlank(formTemplate.getPermsJson())) {
            return new ArrayList<>();
        }
        try {
            List<FormTemplatePermission> list = JsonUtils.parseArray(formTemplate.getPermsJson(), FormTemplatePermission.class);
            return list == null ? new ArrayList<>() : list;
        } catch (Exception e) {
            log.warn("[readLegacyPermsJson] 权限矩阵解析失败，按空处理：templateId={}", templateId, e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<VersionDiffVO> diffVersions(Long versionIdA, Long versionIdB) {
        FormTemplateVersionDO versionA = requireVersion(versionIdA);
        FormTemplateVersionDO versionB = requireVersion(versionIdB);
        if (!Objects.equals(versionA.getTemplateId(), versionB.getTemplateId())) {
            throw exception(ErrorCodeConstants.FORM_VERSION_NOT_EXISTS);
        }
        return diff(schemaFieldsOf(versionA), schemaFieldsOf(versionB));
    }

    @Override
    public UrlProbeResult connectTest(String url) {
        UrlProbeUtil.Result result = UrlProbeUtil.probe(url, 3000);
        return new UrlProbeResult(result.reachable(), result.status(), result.costMs(),
                result.targetUrl(), result.message());
    }

    // ==================================================================
    //  内部方法
    // ==================================================================

    /** 按字段 key 维度做版本对比：先按旧版本顺序，再把只在新版本出现的字段追加到末尾 */
    private List<VersionDiffVO> diff(List<SchemaField> oldFields, List<SchemaField> newFields) {
        Map<String, SchemaField> oldMap = indexByKey(oldFields);
        Map<String, SchemaField> newMap = indexByKey(newFields);

        List<VersionDiffVO> rows = new ArrayList<>();
        Set<String> visited = new LinkedHashSet<>();
        for (Map.Entry<String, SchemaField> e : oldMap.entrySet()) {
            visited.add(e.getKey());
            rows.add(buildDiffRow(e.getKey(), e.getValue(), newMap.get(e.getKey())));
        }
        for (Map.Entry<String, SchemaField> e : newMap.entrySet()) {
            if (visited.contains(e.getKey())) {
                continue;
            }
            rows.add(buildDiffRow(e.getKey(), null, e.getValue()));
        }
        return rows;
    }

    private VersionDiffVO buildDiffRow(String key, SchemaField before, SchemaField after) {
        VersionDiffVO vo = new VersionDiffVO();
        vo.setFieldKey(key);
        SchemaField labelSource = after != null ? after : before;
        vo.setFieldLabel(labelSource == null ? key : StrUtil.blankToDefault(labelSource.getLabel(), key));

        if (before == null) {
            vo.setDiffType(FormConstants.DIFF_ADD);
            vo.setAfterDesc(describe(after));
        } else if (after == null) {
            vo.setDiffType(FormConstants.DIFF_DEL);
            vo.setBeforeDesc(describe(before));
        } else {
            String d1 = describe(before);
            String d2 = describe(after);
            vo.setBeforeDesc(d1);
            vo.setAfterDesc(d2);
            vo.setDiffType(d1.equals(d2) ? FormConstants.DIFF_SAME : FormConstants.DIFF_MOD);
        }
        return vo;
    }

    private Map<String, SchemaField> indexByKey(List<SchemaField> fields) {
        Map<String, SchemaField> map = new LinkedHashMap<>();
        if (fields == null) {
            return map;
        }
        for (SchemaField f : fields) {
            if (f != null && StrUtil.isNotBlank(f.getKey())) {
                map.put(f.getKey(), f);
            }
        }
        return map;
    }

    /**
     * 把字段定义渲染成一行「人可读描述」。
     *
     * <p>两侧都用本方法生成，因此「描述相同」等价于「字段定义相同」——
     * 不需要为 SchemaField 重写 equals，新增属性时也不会忘记同步比较逻辑。
     */
    private String describe(SchemaField f) {
        if (f == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(StrUtil.blankToDefault(f.getLabel(), f.getKey()))
                .append("（").append(WIDGET_LABELS.getOrDefault(
                        StrUtil.emptyToDefault(f.getType(), ""), StrUtil.emptyToDefault(f.getType(), "未知")))
                .append("）");
        if (Boolean.TRUE.equals(f.getRequired())) {
            sb.append("·必填");
        }
        if (Boolean.TRUE.equals(f.getInList())) {
            sb.append("·列表显示");
        }
        if (Boolean.TRUE.equals(f.getDisabled())) {
            sb.append("·已禁用");
        }
        if (StrUtil.isNotBlank(f.getDictCode())) {
            sb.append("·字典:").append(f.getDictCode());
        }
        if (StrUtil.isNotBlank(f.getPlaceholder())) {
            sb.append("·提示:").append(f.getPlaceholder());
        }
        if (f.getDefaultValue() != null) {
            sb.append("·默认:").append(f.getDefaultValue());
        }
        if (f.getOptions() != null && !f.getOptions().isEmpty()) {
            sb.append("·选项×").append(f.getOptions().size());
        }
        SchemaField.FieldRules rules = f.getRules();
        if (rules != null) {
            String ruleDesc = describeRules(rules);
            if (StrUtil.isNotBlank(ruleDesc)) {
                sb.append("·规则:").append(ruleDesc);
            }
        }
        SchemaField.ShowIf showIf = f.getShowIf();
        if (showIf != null && showIf.active()) {
            sb.append("·显隐×").append(showIf.getConds().size())
                    .append("/").append(StrUtil.blankToDefault(showIf.getLogic(), "AND"));
        }
        return sb.toString();
    }

    /** 校验规则的紧凑描述 —— 必须覆盖 FieldRules 的每一个字段 */
    private static String describeRules(SchemaField.FieldRules r) {
        StringBuilder sb = new StringBuilder();
        if (r.getMinLen() != null) {
            sb.append("len≥").append(r.getMinLen()).append(' ');
        }
        if (r.getMaxLen() != null) {
            sb.append("len≤").append(r.getMaxLen()).append(' ');
        }
        if (r.getMinVal() != null) {
            sb.append("≥").append(r.getMinVal()).append(' ');
        }
        if (r.getMaxVal() != null) {
            sb.append("≤").append(r.getMaxVal()).append(' ');
        }
        if (StrUtil.isNotBlank(r.getRegex())) {
            sb.append("regex:").append(r.getRegex()).append(' ');
        }
        if (Boolean.TRUE.equals(r.getUnique())) {
            sb.append("unique ");
        }
        if (StrUtil.isNotBlank(r.getMessage())) {
            sb.append("msg:").append(r.getMessage());
        }
        return sb.toString().trim();
    }

    private List<SchemaField> schemaFieldsOf(FormTemplateVersionDO version) {
        return formSchemaConverter.toFields(version.getConf(), version.getFields());
    }

    /**
     * 统计业务字段数：不含 {@code divider} / {@code desc} 布局控件（与前端「控件数」口径一致）。
     */
    private int countDataFields(FormTemplateDO template) {
        List<SchemaField> fields = formSchemaConverter.toFields(template.getConf(), template.getFields());
        if (CollUtil.isEmpty(fields)) {
            return 0;
        }
        int count = 0;
        for (SchemaField f : fields) {
            if (f == null) {
                continue;
            }
            String type = f.getType();
            if (FormConstants.WIDGET_DIVIDER.equals(type) || FormConstants.WIDGET_DESC.equals(type)) {
                continue;
            }
            count++;
        }
        return count;
    }

    private FormTemplateVersionDO requireVersion(Long versionId) {
        FormTemplateVersionDO version = formTemplateVersionMapper.selectById(versionId);
        if (version == null) {
            throw exception(ErrorCodeConstants.FORM_VERSION_NOT_EXISTS);
        }
        return version;
    }

    /**
     * 补齐列表行的审计字段（对齐 dtps 的 {@code FormTemplateVO} 契约）。
     *
     * <p>yudao {@code BaseDO} 里的创建人/更新人字段叫 {@code creator}/{@code updater}（存用户 id），
     * 而前端模板列表按 dtps 契约读 {@code createBy}/{@code updateBy}（出参给姓名），
     * 二者字段名不一致，{@code BeanUtils.toBean} 无法自动映射，这里手动搬运并批量把 id 转成姓名。
     *
     * <p>createTime / updateTime 字段名与 {@code BaseDO} 一致，已由 {@code BeanUtils.toBean} 自动带出，
     * 此处无需重复设置。
     */
    private void fillAuditFields(List<FormTemplateListVO> rows, List<FormTemplateDO> records) {
        if (rows.isEmpty()) {
            return;
        }
        // 收集所有需要解析的用户 id（creator + updater）
        List<Long> ids = new ArrayList<>(records.size() * 2);
        for (FormTemplateDO tpl : records) {
            addUserId(ids, tpl.getCreator());
            addUserId(ids, tpl.getUpdater());
        }
        Map<Long, String> names = resolveNames(ids);
        for (int i = 0; i < rows.size(); i++) {
            FormTemplateListVO vo = rows.get(i);
            FormTemplateDO tpl = records.get(i);
            vo.setCreateBy(resolveName(names, tpl.getCreator()));
            vo.setUpdateBy(resolveName(names, tpl.getUpdater()));
        }
    }

    /** 单条 DO → 详情 VO：搬运审计字段并把 creator/updater 转成姓名 */
    private FormTemplateRespVO toRespVO(FormTemplateDO tpl) {
        if (tpl == null) {
            return null;
        }
        FormTemplateRespVO vo = BeanUtils.toBean(tpl, FormTemplateRespVO.class);
        List<Long> ids = new ArrayList<>(2);
        addUserId(ids, tpl.getCreator());
        addUserId(ids, tpl.getUpdater());
        Map<Long, String> names = resolveNames(ids);
        vo.setCreateBy(resolveName(names, tpl.getCreator()));
        vo.setUpdateBy(resolveName(names, tpl.getUpdater()));
        return vo;
    }

    /** 批量把用户 id 解析成姓名；失败或解析不到时返回空 map，调用方回退原始 id */
    private Map<Long, String> resolveNames(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            return adminUserApi.getUserList(ids).stream()
                    .filter(u -> u != null && StrUtil.isNotBlank(u.getNickname()))
                    .collect(Collectors.toMap(AdminUserRespDTO::getId, AdminUserRespDTO::getNickname, (a, b) -> a));
        } catch (Exception e) {
            // 姓名只是展示增强，取不到就回退为原始 id，不能因此让列表失败
            log.warn("[resolveNames] 用户姓名解析失败，回退展示用户 id：{}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    /** 解析出参姓名：能查到就返回姓名，查不到回退原始 id（保持「字段非空」的可读性） */
    private static String resolveName(Map<Long, String> names, String userId) {
        Long id = toUserId(userId);
        return id != null && names.containsKey(id) ? names.get(id) : userId;
    }

    private static void addUserId(List<Long> ids, String userId) {
        Long id = toUserId(userId);
        if (id != null) {
            ids.add(id);
        }
    }

    private static Long toUserId(String userId) {
        if (StrUtil.isBlank(userId) || !StrUtil.isNumeric(userId)) {
            return null;
        }
        try {
            return Long.valueOf(userId);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 设计器配置校验（保存草稿/上线前的兜底）。
     *
     * <p>只做「结构合法性」校验，不做业务规则校验：
     * <ul>
     *   <li>conf 必须是合法 JSON（为空表示还没设计，允许）；</li>
     *   <li>每个 field 必须是合法 JSON 且能取到字段 key；</li>
     *   <li>字段 key 不允许重复，也不允许占用 {@code _meta} 保留前缀。</li>
     * </ul>
     */
    private void validateSchema(String conf, List<String> fields) {
        if (StrUtil.isNotBlank(conf)) {
            try {
                JsonUtils.parseTree(conf);
            } catch (Exception e) {
                throw exception(ErrorCodeConstants.FORM_TEMPLATE_SCHEMA_INVALID, "conf 不是合法的 JSON");
            }
        }
        if (fields == null || fields.isEmpty()) {
            return;
        }
        Set<String> keys = new LinkedHashSet<>();
        for (int i = 0; i < fields.size(); i++) {
            String raw = fields.get(i);
            if (StrUtil.isBlank(raw)) {
                continue;
            }
            var node = parseFieldNode(raw, i + 1);
            String key = firstText(node, "field", "vModel", "__vModel__", "name", "prop");
            if (StrUtil.isBlank(key)) {
                throw exception(ErrorCodeConstants.FORM_TEMPLATE_SCHEMA_INVALID,
                        "第 " + (i + 1) + " 个控件缺少字段标识");
            }
            if (key.startsWith(FormConstants.META_KEY_PREFIX)) {
                throw exception(ErrorCodeConstants.FORM_TEMPLATE_SCHEMA_INVALID,
                        "字段标识不能以 " + FormConstants.META_KEY_PREFIX + " 开头（系统保留）");
            }
            if (!keys.add(key)) {
                throw exception(ErrorCodeConstants.FORM_TEMPLATE_SCHEMA_INVALID, "字段标识重复：" + key);
            }
        }
    }

    private tools.jackson.databind.JsonNode parseFieldNode(String raw, int index) {
        try {
            return JsonUtils.parseTree(raw);
        } catch (Exception e) {
            throw exception(ErrorCodeConstants.FORM_TEMPLATE_SCHEMA_INVALID,
                    "第 " + index + " 个控件不是合法的 JSON");
        }
    }

    private static String firstText(tools.jackson.databind.JsonNode node, String... names) {
        if (node == null || !node.isObject()) {
            return null;
        }
        for (String name : names) {
            var v = node.get(name);
            if (v != null && v.isValueNode() && StrUtil.isNotBlank(v.asText())) {
                return StrUtil.trim(v.asText());
            }
        }
        return null;
    }

    /** 只把非空字段写回实体，避免局部更新把未提交的列清空 */
    private static void applyNonNull(FormTemplateSaveReqVO reqVO, FormTemplateDO target) {
        if (reqVO.getName() != null) {
            target.setName(reqVO.getName());
        }
        if (reqVO.getCategory() != null) {
            target.setCategory(reqVO.getCategory());
        }
        if (reqVO.getStatus() != null) {
            target.setStatus(reqVO.getStatus());
        }
        if (reqVO.getSubjectType() != null) {
            target.setSubjectType(reqVO.getSubjectType());
        }
        if (reqVO.getRoute() != null) {
            target.setRoute(reqVO.getRoute());
        }
        if (reqVO.getApiAdd() != null) {
            target.setApiAdd(reqVO.getApiAdd());
        }
        if (reqVO.getApiEdit() != null) {
            target.setApiEdit(reqVO.getApiEdit());
        }
        if (reqVO.getApiDetail() != null) {
            target.setApiDetail(reqVO.getApiDetail());
        }
        if (reqVO.getApiList() != null) {
            target.setApiList(reqVO.getApiList());
        }
        if (reqVO.getConf() != null) {
            target.setConf(reqVO.getConf());
        }
        if (reqVO.getFields() != null) {
            target.setFields(reqVO.getFields());
        }
        if (reqVO.getSchemaJson() != null) {
            target.setSchemaJson(reqVO.getSchemaJson());
        }
        if (reqVO.getDescription() != null) {
            target.setDescription(reqVO.getDescription());
        }
        if (reqVO.getPermsJson() != null) {
            target.setPermsJson(reqVO.getPermsJson());
        }
        if (reqVO.getProcessDefinitionKey() != null) {
            target.setProcessDefinitionKey(reqVO.getProcessDefinitionKey());
        }
        if (reqVO.getRemark() != null) {
            target.setRemark(reqVO.getRemark());
        }
    }

    private FormTemplateDO validateFormTemplateExists(Long id) {
        FormTemplateDO formTemplate = formTemplateMapper.selectById(id);
        if (formTemplate == null) {
            throw exception(ErrorCodeConstants.FORM_TEMPLATE_NOT_EXISTS);
        }
        return formTemplate;
    }

    private void validateCodeUnique(String code, Long excludeId) {
        FormTemplateDO formTemplate = formTemplateMapper.selectByCode(code);
        if (formTemplate != null && !formTemplate.getId().equals(excludeId)) {
            throw exception(ErrorCodeConstants.FORM_TEMPLATE_CODE_DUPLICATE, code);
        }
    }

    private String generateTemplateCode() {
        String base = "cjkmb_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String code = base;
        int suffix = 1;
        // 同一秒内多次新增时追加序号，避免唯一键冲突
        while (formTemplateMapper.selectByCode(code) != null) {
            code = base + "_" + suffix++;
        }
        return code;
    }

    private void validateCodeFormat(String code) {
        // 与 dtps 完全一致：字母 / 数字 / 下划线，1-30 位；不能以中划线、句点等历史字符开头
        if (code == null || !code.matches(CODE_PATTERN)) {
            throw exception(ErrorCodeConstants.FORM_TEMPLATE_CODE_INVALID, code);
        }
    }

}
