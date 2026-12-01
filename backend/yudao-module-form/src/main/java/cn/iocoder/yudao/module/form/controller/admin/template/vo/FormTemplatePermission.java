package cn.iocoder.yudao.module.form.controller.admin.template.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 模板级权限矩阵条目（存放在 {@code form_template.perms_json} 里）。
 *
 * <p>与 dtps 一致：一条记录 = 一个角色在该模板上的动作开关。
 * 1 表示允许，0 表示禁止。
 */
@Data
public class FormTemplatePermission {

    @Schema(description = "主键（新增时留空由后端生成）")
    private Long id;

    @Schema(description = "所属模板 ID")
    private Long templateId;

    @Schema(description = "角色编码（对应 system_role.code）")
    private String roleCode;

    @Schema(description = "1 可查看 / 0 否")
    private Integer canView;

    @Schema(description = "1 可新增 / 0 否")
    private Integer canAdd;

    @Schema(description = "1 可编辑 / 0 否")
    private Integer canEdit;

    @Schema(description = "1 可删除 / 0 否")
    private Integer canDelete;
}
