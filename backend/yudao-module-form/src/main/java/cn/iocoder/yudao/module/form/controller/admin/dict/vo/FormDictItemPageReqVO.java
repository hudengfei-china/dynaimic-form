package cn.iocoder.yudao.module.form.controller.admin.dict.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class FormDictItemPageReqVO extends PageParam {

    @Schema(description = "字典编码")
    private String dictType;

    @Schema(description = "显示标签，模糊匹配")
    private String label;

    @Schema(description = "状态：0 启用 / 1 停用")
    private Integer status;
}
