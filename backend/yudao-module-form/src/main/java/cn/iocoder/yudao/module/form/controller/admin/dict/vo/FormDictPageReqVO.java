package cn.iocoder.yudao.module.form.controller.admin.dict.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class FormDictPageReqVO extends PageParam {

    @Schema(description = "字典名称，模糊匹配")
    private String name;

    @Schema(description = "字典编码，模糊匹配")
    private String type;
}
