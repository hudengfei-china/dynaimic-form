package cn.iocoder.yudao.module.form.service.template;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.form.controller.admin.template.vo.*;
import cn.iocoder.yudao.module.form.dal.dataobject.template.FormTemplateDO;

import java.util.List;

/**
 * 管理后台 - 表单模板 Service 接口
 *
 * @author 芋道源码
 */
public interface FormTemplateService {

    Long createTemplate(FormTemplateSaveReqVO createReqVO);

    void updateTemplate(FormTemplateSaveReqVO updateReqVO);

    void deleteTemplate(Long id);

    void deleteTemplateList(List<Long> ids);

    FormTemplateDO getTemplate(Long id);

    FormTemplateDO getTemplateByCode(String code);

    /**
     * 模板详情（带审计字段，createBy/updateBy 已转姓名），对齐 dtps {@code /queryById}。
     */
    FormTemplateRespVO getTemplateVO(Long id);

    /**
     * 按编码取模板详情（带审计字段），对齐 dtps 契约。
     */
    FormTemplateRespVO getTemplateVOByCode(String code);

    /**
     * 模板分页列表：带版本数、字段数与当前用户动作权限位，并按「查看权限」过滤。
     */
    PageResult<FormTemplateListVO> getTemplatePage(FormTemplatePageReqVO pageReqVO);

    List<FormTemplateDO> getTemplateList();

    /**
     * 全部模板列表（带审计字段，createBy/updateBy 已转姓名）。
     */
    List<FormTemplateRespVO> getTemplateVOList();

    Long copyTemplate(FormTemplateCopyReqVO copyReqVO);

    void updateTemplateSchema(FormTemplateSchemaReqVO updateReqVO);

    void updateTemplateAddress(FormTemplateAddressReqVO updateReqVO);

    void updateTemplatePerms(FormTemplatePermsReqVO updateReqVO);

    /**
     * 读取权限矩阵（来自 {@code form_template_permission} 表）。
     */
    List<FormTemplatePermission> getTemplatePermissionList(Long templateId);

    /**
     * 覆盖式保存权限矩阵（对齐 dtps {@code savePermissions}）：
     * 未出现在列表里的角色视为收回全部权限。
     */
    void saveTemplatePermissions(Long templateId, List<FormTemplatePermission> permissions);

    /**
     * 求当前用户在某模板上的动作权限位（供表单数据模块复用）。
     */
    boolean[] resolveActionFlags(Long templateId);

    /**
     * 模板版本对比：按字段 key 维度比较两个版本（新增 / 删除 / 修改 / 未变）。
     */
    List<VersionDiffVO> diffVersions(Long versionIdA, Long versionIdB);

    /**
     * 地址连通探测。
     */
    UrlProbeResult connectTest(String url);

}
