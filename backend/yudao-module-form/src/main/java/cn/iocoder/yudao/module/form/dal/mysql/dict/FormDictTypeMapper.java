package cn.iocoder.yudao.module.form.dal.mysql.dict;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.form.controller.admin.dict.vo.FormDictPageReqVO;
import cn.iocoder.yudao.module.form.dal.dataobject.dict.FormDictTypeDO;
import cn.iocoder.yudao.module.form.enums.FormConstants;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface FormDictTypeMapper extends BaseMapperX<FormDictTypeDO> {

    default FormDictTypeDO selectByType(String type) {
        return selectOne(FormDictTypeDO::getType, type);
    }

    default List<FormDictTypeDO> selectDesignerDicts() {
        return selectList(new LambdaQueryWrapperX<FormDictTypeDO>()
                // 数据隔离：设计器下拉只列本板块自己建的字典（FORM_DESIGNER 来源）
                .eq(FormDictTypeDO::getSource, FormConstants.DICT_SOURCE_FORM_DESIGNER)
                .eq(FormDictTypeDO::getStatus, 0));
    }

    default PageResult<FormDictTypeDO> selectPage(FormDictPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<FormDictTypeDO>()
                .likeIfPresent(FormDictTypeDO::getName, reqVO.getName())
                .likeIfPresent(FormDictTypeDO::getType, reqVO.getType())
                .orderByDesc(FormDictTypeDO::getId));
    }
}
