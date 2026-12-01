package cn.iocoder.yudao.module.form.dal.mysql.dict;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.form.controller.admin.dict.vo.FormDictItemPageReqVO;
import cn.iocoder.yudao.module.form.dal.dataobject.dict.FormDictDataDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface FormDictDataMapper extends BaseMapperX<FormDictDataDO> {

    default List<FormDictDataDO> selectByDictType(String dictType) {
        return selectList(new LambdaQueryWrapperX<FormDictDataDO>()
                .eq(FormDictDataDO::getDictType, dictType)
                .orderByAsc(FormDictDataDO::getSort, FormDictDataDO::getId));
    }

    default List<FormDictDataDO> selectEnabledByDictType(String dictType) {
        return selectList(new LambdaQueryWrapperX<FormDictDataDO>()
                .eq(FormDictDataDO::getDictType, dictType)
                .eq(FormDictDataDO::getStatus, 0)
                .orderByAsc(FormDictDataDO::getSort, FormDictDataDO::getId));
    }

    default FormDictDataDO selectByDictTypeAndValue(String dictType, String value) {
        return selectOne(FormDictDataDO::getDictType, dictType, FormDictDataDO::getValue, value);
    }

    default PageResult<FormDictDataDO> selectPage(FormDictItemPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<FormDictDataDO>()
                .eqIfPresent(FormDictDataDO::getDictType, reqVO.getDictType())
                .likeIfPresent(FormDictDataDO::getLabel, reqVO.getLabel())
                .eqIfPresent(FormDictDataDO::getStatus, reqVO.getStatus())
                .orderByAsc(FormDictDataDO::getSort, FormDictDataDO::getId));
    }
}
