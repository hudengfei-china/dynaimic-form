package cn.iocoder.yudao.module.form.service.version;

import cn.iocoder.yudao.module.form.dal.dataobject.version.FormTemplateVersionDO;

import java.util.List;

/**
 * 管理后台 - 表单模板版本 Service 接口
 *
 * @author 芋道源码
 */
public interface FormTemplateVersionService {

    /**
     * 创建新版本（版本号自动递增，状态为 DRAFT）
     *
     * @param templateId  模板 ID
     * @param description 版本描述
     * @return 版本 ID
     */
    Long createVersion(Long templateId, String description);

    /**
     * 更新模板最新 DRAFT 版本的 schema；若不存在则新建
     *
     * @param templateId  模板 ID
     * @param schemaJson  form-create rules JSON
     */
    default void updateVersionSchemaOfDraft(Long templateId, String schemaJson) {
        updateVersionSchemaOfDraft(templateId, schemaJson, null);
    }

    /**
     * 更新模板最新 DRAFT 版本的 conf + fields 快照
     */
    void updateVersionSchemaOfDraft(Long templateId, String conf, List<String> fields);

    /**
     * 更新指定版本的 schema（仅 DRAFT / REJECTED 可编辑）
     *
     * @param versionId  版本 ID
     * @param schemaJson form-create rules JSON
     */
    void updateVersionSchema(Long versionId, String schemaJson);

    /**
     * 保存指定版本的设计器画布（dtps {@code /version/save/schema} 语义）：
     * 原地更新 {@code conf + fields + field_count}，不新增版本号、不改变状态；已发布版本拒绝修改。
     *
     * @param versionId 版本 ID
     * @param conf      设计器 conf JSON
     * @param fields    表单项 JSON 字符串数组
     */
    void saveVersionSchema(Long versionId, String conf, List<String> fields);

    /**
     * 更新指定版本的 address 快照（仅 DRAFT / REJECTED 可编辑）
     *
     * @param versionId   版本 ID
     * @param addressJson 路由/接口 JSON
     */
    void updateVersionAddress(Long versionId, String addressJson);

    /**
     * 更新模板最新 DRAFT 版本的地址快照；不存在则创建草稿版本
     */
    void updateVersionAddressOfDraft(Long templateId, String addressJson);

    /**
     * 查询模板的版本列表
     *
     * @param templateId 模板 ID
     * @return 版本列表
     */
    List<FormTemplateVersionDO> getVersionList(Long templateId);

    /**
     * 查询版本
     *
     * @param versionId 版本 ID
     * @return 版本
     */
    FormTemplateVersionDO getVersion(Long versionId);

    /**
     * 提交发布（委托 bpm 流程）
     *
     * @param versionId 版本 ID
     * @return 版本 ID
     */
    Long submitPublish(Long versionId);

    /**
     * 审批通过后回写：目标版本转 PUBLISHED，其它 PUBLISHED 转 HISTORY
     *
     * @param versionId 版本 ID
     */
    void publish(Long versionId);

    /**
     * 审批驳回后回写：目标版本转 REJECTED
     *
     * @param versionId 版本 ID
     */
    void reject(Long versionId);

    /**
     * 接收 BPM 版本发布审批结果回调
     */
    void onProcessResult(String processInstanceId, String businessKey, Integer status,
                         String reason, String approverId);

}