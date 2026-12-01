package cn.iocoder.yudao.module.system.dal.mysql.dict;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.system.controller.admin.dict.vo.type.DictTypePageReqVO;
import cn.iocoder.yudao.module.system.dal.dataobject.dict.DictTypeDO;
import cn.iocoder.yudao.module.system.enums.dict.DictSourceEnum;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

/**
 * 字典类型 Mapper
 *
 * <p>数据隔离约定：{@code system_dict_type} 被多个菜单/业务板块共用，靠 {@code source} 列区分。
 * 系统管理「字典管理」的查询入口（分页、下拉）恒只返回公共字典（{@code source = COMMON} 及
 * {@code source IS NULL}）；精确查询（{@code selectByType}/{@code selectByName}）不加 source 过滤，
 * 供表单设计器按编码寻址自己的字典。
 */
@Mapper
public interface DictTypeMapper extends BaseMapperX<DictTypeDO> {

    /**
     * 「公共字典编码」子查询 —— 供 {@link DictDataMapper} 等按 {@code dict_type} 关联的表做隔离。
     * 把 {@code source IS NULL} 也算公共字典，已删除的字典排除在外。
     */
    String SQL_COMMON_DICT_TYPE = "SELECT t.type FROM system_dict_type t"
            + " WHERE t.deleted = 0 AND (t.source = '" + DictSourceEnum.COMMON.getSource() + "' OR t.source IS NULL)";

    default PageResult<DictTypeDO> selectPage(DictTypePageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<DictTypeDO>()
                .likeIfPresent(DictTypeDO::getName, reqVO.getName())
                .likeIfPresent(DictTypeDO::getType, reqVO.getType())
                .eqIfPresent(DictTypeDO::getStatus, reqVO.getStatus())
                .betweenIfPresent(DictTypeDO::getCreateTime, reqVO.getCreateTime())
                // 数据隔离：系统管理只查公共字典（source = COMMON 或 source IS NULL 的老数据）
                .and(w -> w.eq(DictTypeDO::getSource, DictSourceEnum.COMMON.getSource())
                        .or().isNull(DictTypeDO::getSource))
                .orderByDesc(DictTypeDO::getId));
    }

    default DictTypeDO selectByType(String type) {
        return selectOne(DictTypeDO::getType, type);
    }

    default DictTypeDO selectByName(String name) {
        return selectOne(DictTypeDO::getName, name);
    }

    /**
     * 公共字典全量列表（下拉选项用）—— 只返回 {@code source = COMMON}（及 {@code source IS NULL}）。
     * 覆盖 MP {@code BaseMapper#selectList()} 的默认语义，堵住「别板块字典不外泄」最易漏的口子。
     */
    @Override
    default java.util.List<DictTypeDO> selectList() {
        return selectList(new LambdaQueryWrapperX<DictTypeDO>()
                .and(w -> w.eq(DictTypeDO::getSource, DictSourceEnum.COMMON.getSource())
                        .or().isNull(DictTypeDO::getSource)));
    }

    @Update("UPDATE system_dict_type SET deleted = 1, deleted_time = #{deletedTime} WHERE id = #{id}")
    void updateToDelete(@Param("id") Long id, @Param("deletedTime") LocalDateTime deletedTime);

}
