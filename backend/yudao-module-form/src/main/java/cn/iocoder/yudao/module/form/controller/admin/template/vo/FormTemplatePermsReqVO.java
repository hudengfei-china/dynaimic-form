package cn.iocoder.yudao.module.form.controller.admin.template.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 表单模板权限更新 Request VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FormTemplatePermsReqVO {

    @Schema(description = "模板 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

    @Schema(description = "权限矩阵 JSON", requiredMode = Schema.RequiredMode.REQUIRED)
    private String permsJson;
}