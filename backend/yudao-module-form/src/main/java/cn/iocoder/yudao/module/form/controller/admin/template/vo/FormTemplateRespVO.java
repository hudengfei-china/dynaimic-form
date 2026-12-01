package cn.iocoder.yudao.module.form.controller.admin.template.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 表单模板 Response VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FormTemplateRespVO {

    @Schema(description = "ID")
    private Long id;

    @Schema(description = "表单编码")
    private String code;

    @Schema(description = "模板名称")
    private String name;

    @Schema(description = "分类")
    private String category;

    @Schema(description = "课题类型")
    private String subjectType;

    @Schema(description = "状态")
    private String status;

    @Schema(description = "当前上线版本 ID")
    private Long currentVersionId;

    @Schema(description = "当前版本号")
    private String currentVersion;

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

    @Schema(description = "创建人（姓名，对齐 dtps 的 createBy）")
    private String createBy;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新人（姓名，对齐 dtps 的 updateBy）")
    private String updateBy;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
