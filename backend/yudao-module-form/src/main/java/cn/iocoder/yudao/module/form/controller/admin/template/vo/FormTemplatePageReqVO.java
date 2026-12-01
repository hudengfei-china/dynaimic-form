package cn.iocoder.yudao.module.form.controller.admin.template.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 表单模板分页 Request VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FormTemplatePageReqVO extends PageParam {

    @Schema(description = "表单编码")
    private String code;

    @Schema(description = "模板名称")
    private String name;

    @Schema(description = "分类")
    private String category;

    @Schema(description = "状态")
    private String status;

    @Schema(description = "课题类型：scene 场景库课题 / common 通用")
    private String subjectType;
}