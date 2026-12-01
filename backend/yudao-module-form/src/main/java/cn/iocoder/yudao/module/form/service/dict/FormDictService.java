package cn.iocoder.yudao.module.form.service.dict;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.form.controller.admin.dict.vo.FormDictItemPageReqVO;
import cn.iocoder.yudao.module.form.controller.admin.dict.vo.FormDictPageReqVO;
import cn.iocoder.yudao.module.form.dal.dataobject.dict.FormDictDataDO;
import cn.iocoder.yudao.module.form.dal.dataobject.dict.FormDictTypeDO;

import java.util.List;
import java.util.Map;

/**
 * 表单字典 Service
 */
public interface FormDictService {

    PageResult<FormDictTypeDO> pageDicts(FormDictPageReqVO reqVO);

    List<FormDictTypeDO> listDesignerDicts();

    FormDictTypeDO getDict(Long id);

    FormDictTypeDO getDictByCode(String dictCode);

    boolean checkDictCodeUnique(String dictCode, Long excludeId);

    FormDictTypeDO addDict(FormDictTypeDO dict);

    boolean updateDict(FormDictTypeDO dict);

    boolean deleteDict(Long id);

    boolean deleteDictBatch(List<Long> ids);

    List<Map<String, Object>> findDictUsage(String dictCode);

    /**
     * 字典项数据值的引用情况：返回引用了「该字典 + 该数据值」的模板与字段。
     */
    List<Map<String, Object>> findItemValueUsage(Long dictId, String itemValue);

    PageResult<FormDictDataDO> pageItems(FormDictItemPageReqVO reqVO);

    List<FormDictDataDO> listItems(String dictType);

    List<FormDictDataDO> listEnabledItemsByCode(String dictCode);

    boolean checkItemValueUnique(String dictType, String value, Long excludeId);

    FormDictDataDO addItem(FormDictDataDO item);

    boolean updateItem(FormDictDataDO item);

    boolean deleteItem(Long id);

    boolean deleteItemBatch(List<Long> ids);
}
