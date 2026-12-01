package cn.iocoder.yudao.module.form.controller.admin.template.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 表单模板列表行 VO = 模板本体 + 统计 + 当前用户动作权限位。
 *
 * <p>权限位对齐 dtps 的 {@code FormTemplateVO#canAdd/canEdit/canDelete}：
 * 前端按它控制操作列按钮，后端按同一套规则做二次校验（{@code FormTemplatePermissionHelper}）。
 *
 * @author 芋道源码
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FormTemplateListVO extends FormTemplateRespVO {

    @Schema(description = "版本总数（含草稿与历史）")
    private Long versionCount;

    @Schema(description = "草稿字段数（不含 divider / desc 布局控件）")
    private Integer fieldCount;

    @Schema(description = "当前用户是否可查看")
    private Boolean canView;

    @Schema(description = "当前用户是否可新增表单数据")
    private Boolean canAdd;

    @Schema(description = "当前用户是否可编辑（含设计、版本、地址）")
    private Boolean canEdit;

    @Schema(description = "当前用户是否可删除")
    private Boolean canDelete;
}
