package cn.iocoder.yudao.module.form.dal.dataobject.dict;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import cn.iocoder.yudao.framework.tenant.core.aop.TenantIgnore;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 表单字典类型 DO，映射到系统字典类型表。
 */
@TableName("system_dict_type")
@KeySequence("system_dict_type_seq")
@Data
@TenantIgnore
public class FormDictTypeDO extends BaseDO {

    @TableId
    private Long id;

    /** 字典名称 */
    private String name;

    /** 字典编码（yudao 中叫 type） */
    private String type;

    /** 0 启用 / 1 停用 */
    private Integer status;

    /** 备注，表单设计器来源以 [FORM_DESIGNER] 开头 */
    private String remark;

    /** 字典来源：COMMON 公共字典 / FORM_DESIGNER 表单设计器-数据字典 */
    private String source;

    private LocalDateTime deletedTime;
}
