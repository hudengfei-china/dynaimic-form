package cn.iocoder.yudao.module.form.service.version;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.bpm.api.task.BpmProcessInstanceApi;
import cn.iocoder.yudao.module.bpm.api.task.dto.BpmProcessInstanceCreateReqDTO;
import cn.iocoder.yudao.module.form.dal.dataobject.template.FormTemplateDO;
import cn.iocoder.yudao.module.form.dal.dataobject.version.FormTemplateVersionDO;
import cn.iocoder.yudao.module.form.dal.mysql.template.FormTemplateMapper;
import cn.iocoder.yudao.module.form.dal.mysql.version.FormTemplateVersionMapper;
import cn.iocoder.yudao.module.form.enums.ErrorCodeConstants;
import cn.iocoder.yudao.module.form.enums.FormConstants;
import cn.iocoder.yudao.module.form.enums.FormVersionStatusEnum;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

/**
 * 管理后台 - 表单模板版本 Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
public class FormTemplateVersionServiceImpl implements FormTemplateVersionService {

    @Resource
    private FormTemplateVersionMapper formTemplateVersionMapper;
    @Resource
    private FormTemplateMapper formTemplateMapper;
    @Resource
    private BpmProcessInstanceApi bpmProcessInstanceApi;

    @Value("${form.data-approval.process-definition-key:cjk_dtbd}")
    private String processDefinitionKey;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createVersion(Long templateId, String description) {
        // 校验模板存在
        FormTemplateDO formTemplate = formTemplateMapper.selectById(templateId);
        if (formTemplate == null) {
            throw exception(ErrorCodeConstants.FORM_TEMPLATE_NOT_EXISTS);
        }

        // 计算版本号：若无 currentVersion → V0.1；若有 → 递增（V0.1 → V0.2）
        String version = generateNextVersion(templateId);

        // 插入版本
        FormTemplateVersionDO versionDO = new FormTemplateVersionDO();
        versionDO.setTemplateId(templateId);
        versionDO.setTemplateCode(formTemplate.getCode());
        versionDO.setVersion(version);
        versionDO.setStatus(FormVersionStatusEnum.DRAFT.getStatus());
        versionDO.setDescription(description);
        versionDO.setConf(formTemplate.getConf());
        versionDO.setFields(formTemplate.getFields());
        versionDO.setSchemaJson(formTemplate.getSchemaJson());
        versionDO.setFieldCount(formTemplate.getFields() == null ? 0 : formTemplate.getFields().size());
        formTemplateVersionMapper.insert(versionDO);
        return versionDO.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateVersionSchemaOfDraft(Long templateId, String conf, List<String> fields) {
        // 查找该模板最新的 DRAFT 版本
        FormTemplateVersionDO draftVersion = selectLatestDraftByTemplateId(templateId);
        if (draftVersion != null) {
            draftVersion.setConf(conf);
            draftVersion.setFields(fields);
            draftVersion.setSchemaJson(conf);
            draftVersion.setFieldCount(fields == null ? 0 : fields.size());
            formTemplateVersionMapper.updateById(draftVersion);
            return;
        }
        // 不存在则新建
        FormTemplateDO formTemplate = formTemplateMapper.selectById(templateId);
        if (formTemplate == null) {
            throw exception(ErrorCodeConstants.FORM_TEMPLATE_NOT_EXISTS);
        }
        String version = generateNextVersion(templateId);
        FormTemplateVersionDO versionDO = new FormTemplateVersionDO();
        versionDO.setTemplateId(templateId);
        versionDO.setTemplateCode(formTemplate.getCode());
        versionDO.setVersion(version);
        versionDO.setStatus(FormVersionStatusEnum.DRAFT.getStatus());
        versionDO.setConf(conf);
        versionDO.setFields(fields);
        versionDO.setSchemaJson(conf);
        versionDO.setFieldCount(fields == null ? 0 : fields.size());
        formTemplateVersionMapper.insert(versionDO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateVersionSchema(Long versionId, String schemaJson) {
        FormTemplateVersionDO version = validateVersionEditable(versionId);
        version.setSchemaJson(schemaJson);
        formTemplateVersionMapper.updateById(version);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveVersionSchema(Long versionId, String conf, List<String> fields) {
        FormTemplateVersionDO version = validateVersionEditable(versionId);
        version.setConf(conf);
        version.setFields(fields);
        // schema_json 是已废弃列，同步一份便于老数据回显
        version.setSchemaJson(conf);
        version.setFieldCount(fields == null ? 0 : fields.size());
        formTemplateVersionMapper.updateById(version);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateVersionAddress(Long versionId, String addressJson) {
        FormTemplateVersionDO version = validateVersionEditable(versionId);
        version.setAddressJson(addressJson);
        formTemplateVersionMapper.updateById(version);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateVersionAddressOfDraft(Long templateId, String addressJson) {
        FormTemplateVersionDO draft = selectLatestDraftByTemplateId(templateId);
        if (draft == null) {
            Long versionId = createVersion(templateId, "地址配置");
            draft = formTemplateVersionMapper.selectById(versionId);
        }
        if (draft != null) {
            draft.setAddressJson(addressJson);
            formTemplateVersionMapper.updateById(draft);
        }
    }

    @Override
    public List<FormTemplateVersionDO> getVersionList(Long templateId) {
        return formTemplateVersionMapper.selectListByTemplateId(templateId);
    }

    @Override
    public FormTemplateVersionDO getVersion(Long versionId) {
        return formTemplateVersionMapper.selectById(versionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submitPublish(Long versionId) {
        FormTemplateVersionDO version = validateVersionEditable(versionId);
        FormTemplateDO template = formTemplateMapper.selectById(version.getTemplateId());
        if (template == null) {
            throw exception(ErrorCodeConstants.FORM_TEMPLATE_NOT_EXISTS);
        }
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        if (userId == null) {
            throw new IllegalStateException("当前未登录，无法提交版本审批");
        }

        String key = StrUtil.isNotBlank(template.getProcessDefinitionKey())
                ? template.getProcessDefinitionKey() : processDefinitionKey;
        BpmProcessInstanceCreateReqDTO reqDTO = new BpmProcessInstanceCreateReqDTO();
        reqDTO.setProcessDefinitionKey(key);
        reqDTO.setBusinessKey(FormConstants.BUSINESS_KEY_PREFIX_VERSION + versionId);
        Map<String, Object> variables = new LinkedHashMap<>();
        variables.put("formCode", template.getCode());
        variables.put("formTemplateId", template.getId());
        variables.put("versionId", versionId);
        variables.put("version", version.getVersion());
        reqDTO.setVariables(variables);

        String processInstanceId = bpmProcessInstanceApi.createProcessInstance(userId, reqDTO);
        version.setStatus(FormVersionStatusEnum.APPROVING.getStatus());
        version.setProcessInstanceId(processInstanceId);
        formTemplateVersionMapper.updateById(version);
        return versionId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onProcessResult(String processInstanceId, String businessKey, Integer status,
                                String reason, String approverId) {
        if (StrUtil.isBlank(businessKey) || !businessKey.startsWith(FormConstants.BUSINESS_KEY_PREFIX_VERSION)) {
            return;
        }
        Long versionId;
        try {
            versionId = Long.valueOf(businessKey.substring(FormConstants.BUSINESS_KEY_PREFIX_VERSION.length()));
        } catch (NumberFormatException ex) {
            return;
        }
        FormTemplateVersionDO version = formTemplateVersionMapper.selectById(versionId);
        if (version == null || !Objects.equals(processInstanceId, version.getProcessInstanceId())) {
            return;
        }
        if (FormConstants.BPM_STATUS_APPROVE.equals(status)) {
            version.setPublishTime(LocalDateTime.now());
            version.setPublishBy(approverId);
            publish(versionId);
        } else if (FormConstants.BPM_STATUS_REJECT.equals(status)) {
            version.setChangeLog(StrUtil.blankToDefault(reason, "审批不通过"));
            reject(versionId);
        } else if (FormConstants.BPM_STATUS_CANCEL.equals(status)) {
            version.setStatus(FormVersionStatusEnum.DRAFT.getStatus());
            formTemplateVersionMapper.updateById(version);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publish(Long versionId) {
        FormTemplateVersionDO version = formTemplateVersionMapper.selectById(versionId);
        if (version == null) {
            throw exception(ErrorCodeConstants.FORM_VERSION_NOT_EXISTS);
        }
        // 重复发布保护：已是上线版本无需再次发布（审批通过回调走 publish 时状态是 APPROVING，不受影响）
        if (FormVersionStatusEnum.isPublished(version.getStatus())) {
            throw exception(ErrorCodeConstants.FORM_VERSION_CANNOT_EDIT, version.getStatus());
        }
        // a. 目标版本状态 = PUBLISHED
        version.setStatus(FormVersionStatusEnum.PUBLISHED.getStatus());
        formTemplateVersionMapper.updateById(version);
        // b. 同模板其它 PUBLISHED 转 HISTORY
        List<FormTemplateVersionDO> list = formTemplateVersionMapper.selectListByTemplateId(version.getTemplateId());
        for (FormTemplateVersionDO item : list) {
            if (!item.getId().equals(versionId)
                    && FormVersionStatusEnum.PUBLISHED.getStatus().equals(item.getStatus())) {
                item.setStatus(FormVersionStatusEnum.HISTORY.getStatus());
                formTemplateVersionMapper.updateById(item);
            }
        }
        // c. 回写 form_template：版本号 + 版本 ID + 状态
        FormTemplateDO formTemplate = formTemplateMapper.selectById(version.getTemplateId());
        if (formTemplate != null) {
            formTemplate.setCurrentVersion(version.getVersion());
            formTemplate.setCurrentVersionId(version.getId());
            formTemplate.setStatus("PUBLISHED");
            formTemplateMapper.updateById(formTemplate);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long versionId) {
        FormTemplateVersionDO version = formTemplateVersionMapper.selectById(versionId);
        if (version == null) {
            throw exception(ErrorCodeConstants.FORM_VERSION_NOT_EXISTS);
        }
        version.setStatus(FormVersionStatusEnum.REJECTED.getStatus());
        formTemplateVersionMapper.updateById(version);
    }

    private FormTemplateVersionDO validateVersionEditable(Long versionId) {
        FormTemplateVersionDO version = formTemplateVersionMapper.selectById(versionId);
        if (version == null) {
            throw exception(ErrorCodeConstants.FORM_VERSION_NOT_EXISTS);
        }
        String status = version.getStatus();
        if (FormVersionStatusEnum.isApproving(status)
                || FormVersionStatusEnum.isPublished(status)
                || FormVersionStatusEnum.isHistory(status)) {
            throw exception(ErrorCodeConstants.FORM_VERSION_CANNOT_EDIT, version.getStatus());
        }
        return version;
    }

    private FormTemplateVersionDO selectLatestDraftByTemplateId(Long templateId) {
        List<FormTemplateVersionDO> list = formTemplateVersionMapper.selectListByTemplateId(templateId);
        return list.stream()
                .filter(v -> FormVersionStatusEnum.isDraft(v.getStatus()))
                .max((a, b) -> a.getId().compareTo(b.getId()))
                .orElse(null);
    }

    /**
     * 推导下一个版本号（对齐 dtps：创建时确定并永远固定，发布不再改写）。
     *
     * <p>取已有版本号里最大的一组 {@code (major, minor)}，返回 {@code major.(minor+1)}；
     * 一个版本都没有时从 {@link FormConstants#DEFAULT_INITIAL_VERSION}（{@code V1.0}）起步。
     */
    private String generateNextVersion(Long templateId) {
        List<FormTemplateVersionDO> list = formTemplateVersionMapper.selectListByTemplateId(templateId);
        int major = 0;
        int minor = 0;
        boolean any = false;
        for (FormTemplateVersionDO item : list) {
            int[] parsed = parseVersion(item.getVersion());
            if (parsed == null) {
                continue;
            }
            any = true;
            if (parsed[0] > major || (parsed[0] == major && parsed[1] > minor)) {
                major = parsed[0];
                minor = parsed[1];
            }
        }
        if (!any) {
            return FormConstants.DEFAULT_INITIAL_VERSION;
        }
        return "V" + major + "." + (minor + 1);
    }

    /** 解析 {@code Vx.y}；解析失败返回 {@code null}（历史脏数据不参与版本号推导） */
    private static int[] parseVersion(String version) {
        if (StrUtil.isBlank(version)) {
            return null;
        }
        String s = version.trim();
        if (s.startsWith("V") || s.startsWith("v")) {
            s = s.substring(1);
        }
        int dot = s.indexOf('.');
        if (dot <= 0) {
            return null;
        }
        try {
            return new int[] { Integer.parseInt(s.substring(0, dot).trim()),
                    Integer.parseInt(s.substring(dot + 1).trim()) };
        } catch (NumberFormatException e) {
            return null;
        }
    }

}