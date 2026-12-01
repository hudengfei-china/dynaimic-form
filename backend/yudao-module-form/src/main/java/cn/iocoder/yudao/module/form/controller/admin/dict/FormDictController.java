package cn.iocoder.yudao.module.form.controller.admin.dict;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.form.controller.admin.dict.vo.FormDictItemPageReqVO;
import cn.iocoder.yudao.module.form.controller.admin.dict.vo.FormDictPageReqVO;
import cn.iocoder.yudao.module.form.dal.dataobject.dict.FormDictDataDO;
import cn.iocoder.yudao.module.form.dal.dataobject.dict.FormDictTypeDO;
import cn.iocoder.yudao.module.form.service.dict.FormDictService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - 表单字典
 *
 * 权限设计：对齐 dtps —— 不使用方法级 @PreAuthorize，模板级权限由业务层权限矩阵控制。
 */
@Tag(name = "管理后台 - 表单字典")
@RestController
@RequestMapping("/form/dict")
@Validated
public class FormDictController {

    @Resource
    private FormDictService formDictService;

    @GetMapping("/list")
    @Operation(summary = "字典分页列表")
    public CommonResult<PageResult<FormDictTypeDO>> list(@Validated FormDictPageReqVO reqVO) {
        return success(formDictService.pageDicts(reqVO));
    }

    @GetMapping("/listAll")
    @Operation(summary = "设计器来源字典全量列表")
    public CommonResult<List<FormDictTypeDO>> listAll() {
        return success(formDictService.listDesignerDicts());
    }

    @GetMapping("/queryById")
    @Operation(summary = "字典详情")
    public CommonResult<FormDictTypeDO> queryById(@RequestParam("id") Long id) {
        return success(formDictService.getDict(id));
    }

    @GetMapping("/queryByCode")
    @Operation(summary = "按编码取字典")
    public CommonResult<FormDictTypeDO> queryByCode(@RequestParam("dictCode") String dictCode) {
        return success(formDictService.getDictByCode(dictCode));
    }

    @GetMapping("/checkCode")
    @Operation(summary = "字典编码唯一性校验")
    public CommonResult<Boolean> checkCode(@RequestParam("dictCode") String dictCode,
                                           @RequestParam(value = "excludeId", required = false) Long excludeId) {
        return success(formDictService.checkDictCodeUnique(dictCode, excludeId));
    }

    @PostMapping("/add")
    @Operation(summary = "新增字典")
    public CommonResult<FormDictTypeDO> add(@RequestBody FormDictTypeDO dict) {
        return success(formDictService.addDict(dict));
    }

    @PutMapping("/edit")
    @Operation(summary = "编辑字典")
    public CommonResult<Boolean> edit(@RequestBody FormDictTypeDO dict) {
        return success(formDictService.updateDict(dict));
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除字典")
    public CommonResult<Boolean> delete(@RequestParam("id") Long id) {
        return success(formDictService.deleteDict(id));
    }

    @DeleteMapping("/deleteBatch")
    @Operation(summary = "批量删除字典")
    public CommonResult<Boolean> deleteBatch(@RequestParam("ids") String ids) {
        return success(formDictService.deleteDictBatch(splitLongIds(ids)));
    }

    @GetMapping("/usage")
    @Operation(summary = "字典引用情况")
    public CommonResult<List<Map<String, Object>>> usage(@RequestParam("dictCode") String dictCode) {
        return success(formDictService.findDictUsage(dictCode));
    }

    @GetMapping("/item/page")
    @Operation(summary = "字典项分页列表")
    public CommonResult<PageResult<FormDictDataDO>> itemPage(@Validated FormDictItemPageReqVO reqVO) {
        return success(formDictService.pageItems(reqVO));
    }

    @GetMapping("/item/list")
    @Operation(summary = "字典项列表")
    public CommonResult<List<FormDictDataDO>> itemList(@RequestParam("dictId") Long dictId) {
        FormDictTypeDO dict = formDictService.getDict(dictId);
        return success(formDictService.listItems(dict.getType()));
    }

    @GetMapping("/item/listByCode")
    @Operation(summary = "按字典编码取启用字典项")
    public CommonResult<List<FormDictDataDO>> itemListByCode(@RequestParam("dictCode") String dictCode) {
        return success(formDictService.listEnabledItemsByCode(dictCode));
    }

    @GetMapping("/item/checkValue")
    @Operation(summary = "字典项数据值唯一性校验")
    public CommonResult<Boolean> itemCheckValue(@RequestParam("dictId") Long dictId,
                                                @RequestParam("itemValue") String itemValue,
                                                @RequestParam(value = "excludeId", required = false) Long excludeId) {
        FormDictTypeDO dict = formDictService.getDict(dictId);
        return success(formDictService.checkItemValueUnique(dict.getType(), itemValue, excludeId));
    }

    @GetMapping("/item/usage")
    @Operation(summary = "字典项数据值引用情况")
    public CommonResult<List<Map<String, Object>>> itemUsage(@RequestParam("dictId") Long dictId,
                                                             @RequestParam("itemValue") String itemValue) {
        return success(formDictService.findItemValueUsage(dictId, itemValue));
    }

    @PostMapping("/item/add")
    @Operation(summary = "新增字典项")
    public CommonResult<FormDictDataDO> itemAdd(@RequestBody FormDictDataDO item) {
        return success(formDictService.addItem(item));
    }

    @PutMapping("/item/edit")
    @Operation(summary = "编辑字典项")
    public CommonResult<Boolean> itemEdit(@RequestBody FormDictDataDO item) {
        return success(formDictService.updateItem(item));
    }

    @DeleteMapping("/item/delete")
    @Operation(summary = "删除字典项")
    public CommonResult<Boolean> itemDelete(@RequestParam("id") Long id) {
        return success(formDictService.deleteItem(id));
    }

    @DeleteMapping("/item/deleteBatch")
    @Operation(summary = "批量删除字典项")
    public CommonResult<Boolean> itemDeleteBatch(@RequestParam("ids") String ids) {
        return success(formDictService.deleteItemBatch(splitLongIds(ids)));
    }

    private static List<Long> splitLongIds(String ids) {
        List<Long> result = new ArrayList<>();
        if (StrUtil.isBlank(ids)) {
            return result;
        }
        for (String id : StrUtil.split(ids, ',')) {
            if (StrUtil.isNumeric(id)) {
                result.add(Long.valueOf(id));
            }
        }
        return result;
    }
}
