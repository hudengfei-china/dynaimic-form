package cn.iocoder.yudao.module.form.dal.mysql.data;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.form.dal.dataobject.data.FormDataVersionDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface FormDataVersionMapper extends BaseMapperX<FormDataVersionDO> {

    default List<FormDataVersionDO> selectListByDataId(Long dataId) {
        return selectList(new LambdaQueryWrapperX<FormDataVersionDO>()
                .eq(FormDataVersionDO::getDataId, dataId)
                .orderByDesc(FormDataVersionDO::getVerNo));
    }

    default FormDataVersionDO selectByDataIdAndVerNo(Long dataId, Integer verNo) {
        return selectOne(FormDataVersionDO::getDataId, dataId, FormDataVersionDO::getVerNo, verNo);
    }

    default FormDataVersionDO selectByIdAndDataId(Long id, Long dataId) {
        return selectOne(FormDataVersionDO::getId, id, FormDataVersionDO::getDataId, dataId);
    }

    default FormDataVersionDO selectApprovingByDataId(Long dataId) {
        return selectOne(new LambdaQueryWrapperX<FormDataVersionDO>()
                .eq(FormDataVersionDO::getDataId, dataId)
                .eq(FormDataVersionDO::getApproveStatus, "APPROVING")
                .orderByDesc(FormDataVersionDO::getVerNo));
    }
}
