package cn.iocoder.yudao.module.form.dal.mysql.data;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.form.controller.admin.data.vo.FormDataPageReqVO;
import cn.iocoder.yudao.module.form.dal.dataobject.data.FormDataDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface FormDataMapper extends BaseMapperX<FormDataDO> {

    default FormDataDO selectByTemplateAndId(Long templateId, Long dataId) {
        return selectOne(FormDataDO::getFormTemplateId, templateId, FormDataDO::getId, dataId);
    }

    default List<FormDataDO> selectByTemplateId(Long templateId) {
        return selectList(FormDataDO::getFormTemplateId, templateId);
    }

    default PageResult<FormDataDO> selectPage(Long templateId, FormDataPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<FormDataDO>()
                .eq(FormDataDO::getFormTemplateId, templateId)
                .likeIfPresent(FormDataDO::getDataJson, reqVO.getKeyword())
                .eqIfPresent(FormDataDO::getFormVersionId, reqVO.getFormVersionId())
                .eqIfPresent(FormDataDO::getApprovalStatus, reqVO.getApprovalStatus())
                .orderByDesc(FormDataDO::getId));
    }
}
