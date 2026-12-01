package cn.iocoder.yudao.module.form.controller.admin.template.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 表单模板地址更新 Request VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FormTemplateAddressReqVO {

    @Schema(description = "模板 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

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
}