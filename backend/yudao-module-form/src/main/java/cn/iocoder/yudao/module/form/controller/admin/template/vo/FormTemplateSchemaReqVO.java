package cn.iocoder.yudao.module.form.controller.admin.template.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 表单模板 schema 更新 Request VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FormTemplateSchemaReqVO {

    @Schema(description = "模板 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

    @Schema(description = "设计器 conf JSON")
    private String conf;

    @Schema(description = "表单项 JSON 字符串数组")
    private List<String> fields;

    @Schema(description = "【已废弃】旧版 schema JSON")
    private String schemaJson;
}
