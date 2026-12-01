package cn.iocoder.yudao.module.form.dal.mysql.template;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.form.dal.dataobject.template.FormTemplatePermissionDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.List;

/**
 * 表单模板角色权限 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface FormTemplatePermissionMapper extends BaseMapperX<FormTemplatePermissionDO> {

    default List<FormTemplatePermissionDO> selectListByTemplateId(Long templateId) {
        return selectList(new LambdaQueryWrapperX<FormTemplatePermissionDO>()
                .eq(FormTemplatePermissionDO::getTemplateId, templateId)
                .orderByAsc(FormTemplatePermissionDO::getRoleCode));
    }

    default List<FormTemplatePermissionDO> selectListByTemplateIds(Collection<Long> templateIds) {
        if (templateIds == null || templateIds.isEmpty()) {
            return List.of();
        }
        return selectList(new LambdaQueryWrapperX<FormTemplatePermissionDO>()
                .in(FormTemplatePermissionDO::getTemplateId, templateIds));
    }

    default int deleteByTemplateId(Long templateId) {
        return delete(new LambdaQueryWrapperX<FormTemplatePermissionDO>()
                .eq(FormTemplatePermissionDO::getTemplateId, templateId));
    }

    default int deleteByTemplateIds(Collection<Long> templateIds) {
        if (templateIds == null || templateIds.isEmpty()) {
            return 0;
        }
        return delete(new LambdaQueryWrapperX<FormTemplatePermissionDO>()
                .in(FormTemplatePermissionDO::getTemplateId, templateIds));
    }
}
