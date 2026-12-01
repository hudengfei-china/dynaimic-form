package cn.iocoder.yudao.module.form.controller.admin.template.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 模板设计器 schema 读写 VO（dtps 风格 {@code /form/template/get/schema|save/schema} 使用）。
 *
 * <p>字段与 dtps 的 {@code FormSchema} 一致：{@code name / conf / fields}。
 *
 * @author 芋道源码
 */
@Data
public class FormSchemaVO {

    @Schema(description = "模板 ID")
    private Long id;

    @Schema(description = "模板名称（dtps 契约里的 name）")
    private String name;

    @Schema(description = "设计器 conf JSON")
    private String conf;

    @Schema(description = "表单项 JSON 字符串数组")
    private List<String> fields;
}
