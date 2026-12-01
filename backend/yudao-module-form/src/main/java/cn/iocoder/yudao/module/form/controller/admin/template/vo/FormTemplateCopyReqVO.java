package cn.iocoder.yudao.module.form.controller.admin.template.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 表单模板复制 Request VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FormTemplateCopyReqVO {

    @Schema(description = "模板 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

    @Schema(description = "新表单编码（留空由后端按「原编码_copy / _copy2…」自动派生）")
    private String code;

    @Schema(description = "新模板名称（留空由后端按「原名（副本）」自动生成）")
    private String name;
}