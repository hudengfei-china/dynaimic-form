package cn.iocoder.yudao.module.form.dal.mysql.version;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.form.dal.dataobject.version.FormTemplateVersionDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 表单模板版本 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface FormTemplateVersionMapper extends BaseMapperX<FormTemplateVersionDO> {

    default List<FormTemplateVersionDO> selectListByTemplateId(Long templateId) {
        return selectList(FormTemplateVersionDO::getTemplateId, templateId);
    }

    default FormTemplateVersionDO selectByTemplateIdAndVersion(Long templateId, String version) {
        return selectOne(FormTemplateVersionDO::getTemplateId, templateId, FormTemplateVersionDO::getVersion, version);
    }

    default FormTemplateVersionDO selectByProcessInstanceId(String processInstanceId) {
        return selectOne(FormTemplateVersionDO::getProcessInstanceId, processInstanceId);
    }

    default FormTemplateVersionDO selectPublishedByTemplateId(Long templateId) {
        return selectOne(FormTemplateVersionDO::getTemplateId, templateId,
            FormTemplateVersionDO::getStatus, cn.iocoder.yudao.module.form.enums.FormConstants.VERSION_STATUS_PUBLISHED);
    }

    /** 按设计器文本检索版本快照（conf 或 fields 任一命中），字典引用查询用 */
    default List<FormTemplateVersionDO> selectByDesignerText(String keyword) {
        return selectList(new LambdaQueryWrapperX<FormTemplateVersionDO>()
                .and(w -> w.like(FormTemplateVersionDO::getConf, keyword)
                        .or().like(FormTemplateVersionDO::getFields, keyword)));
    }

}