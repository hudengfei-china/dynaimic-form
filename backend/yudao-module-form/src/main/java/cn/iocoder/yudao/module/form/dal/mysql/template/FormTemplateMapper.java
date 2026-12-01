package cn.iocoder.yudao.module.form.dal.mysql.template;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.form.dal.dataobject.template.FormTemplateDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 表单模板 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface FormTemplateMapper extends BaseMapperX<FormTemplateDO> {

    default FormTemplateDO selectByCode(String code) {
        return selectOne(FormTemplateDO::getCode, code);
    }

    default List<FormTemplateDO> selectByConfContaining(String keyword) {
        return selectList(new LambdaQueryWrapperX<FormTemplateDO>()
                .like(FormTemplateDO::getConf, keyword));
    }

    /**
     * 按设计器文本检索（conf 或 fields 任一命中）。
     *
     * <p>字典引用查询用：字段定义既可能落在 conf 里，也可能落在 fields 数组里，
     * 只查 conf 会漏掉 form-create v3 的数据。
     */
    default List<FormTemplateDO> selectByDesignerText(String keyword) {
        return selectList(new LambdaQueryWrapperX<FormTemplateDO>()
                .and(w -> w.like(FormTemplateDO::getConf, keyword)
                        .or().like(FormTemplateDO::getFields, keyword)));
    }

}