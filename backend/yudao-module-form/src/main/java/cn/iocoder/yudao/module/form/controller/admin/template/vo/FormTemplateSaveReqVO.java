package cn.iocoder.yudao.module.form.controller.admin.template.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 表单模板保存 Request VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FormTemplateSaveReqVO {

    @Schema(description = "ID，修改时传")
    private Long id;

    @Schema(description = "表单编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String code;

    @Schema(description = "模板名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Schema(description = "分类")
    private String category;

    @Schema(description = "课题类型：scene 场景库课题 / common 通用")
    private String subjectType;

    @Schema(description = "状态", requiredMode = Schema.RequiredMode.REQUIRED)
    private String status;

    @Schema(description = "前端列表路由")
    private String route;

    @Schema(description = "API 地址 - 新增")
    private String apiAdd;

    @Schema(description = "API 地址 - 编辑")
    private String apiEdit;

    @Schema(description = "API 地址 - 详情")
    private String apiDetail;

    @Schema(description = "API 地址 - 列表")
    private String apiList;

    @Schema(description = "设计器 conf JSON")
    private String conf;

    @Schema(description = "表单项 JSON 字符串数组")
    private List<String> fields;

    @Schema(description = "【已废弃】旧版 schema JSON")
    private String schemaJson;

    @Schema(description = "权限矩阵 JSON")
    private String permsJson;

    @Schema(description = "BPM 流程定义 key")
    private String processDefinitionKey;

    @Schema(description = "模板说明")
    private String description;

    @Schema(description = "备注")
    private String remark;
}
