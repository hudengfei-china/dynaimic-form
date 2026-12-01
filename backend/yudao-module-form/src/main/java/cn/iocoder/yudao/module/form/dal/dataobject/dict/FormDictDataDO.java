package cn.iocoder.yudao.module.form.dal.dataobject.dict;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import cn.iocoder.yudao.framework.tenant.core.aop.TenantIgnore;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 表单字典项 DO，映射到系统字典数据表。
 */
@TableName("system_dict_data")
@KeySequence("system_dict_data_seq")
@Data
@TenantIgnore
public class FormDictDataDO extends BaseDO {

    @TableId
    private Long id;

    /** 排序 */
    private Integer sort;

    /** 显示标签 */
    private String label;

    /** 数据值 */
    private String value;

    /** 字典编码 */
    private String dictType;

    /**
     * 所属字典 id（前端新增/编辑字典项时携带）。
     * 非数据库字段：dictType 一律由 Service 按该 id 查库推导，避免前端只传 dictId 时 dictType 落空。
     */
    @TableField(exist = false)
    private Long dictId;

    /** 0 启用 / 1 停用 */
    private Integer status;

    /** 颜色类型 */
    private String colorType;

    /** CSS 样式 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String cssClass;

    /** 备注 */
    private String remark;
}
