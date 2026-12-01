package cn.iocoder.yudao.module.form.controller.admin.data.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 表单数据分页查询
 */
@Data
public class FormDataPageReqVO extends PageParam {

    @Schema(description = "关键字，模糊匹配数据 JSON")
    private String keyword;

    @Schema(description = "录入时模板版本 ID")
    private Long formVersionId;

    @Schema(description = "审批状态")
    private String approvalStatus;
}
