package cn.iocoder.yudao.module.form.controller.admin.data;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.form.controller.admin.data.vo.FormDataCompareVO;
import cn.iocoder.yudao.module.form.controller.admin.data.vo.FormDataDetailVO;
import cn.iocoder.yudao.module.form.controller.admin.data.vo.FormDataDiffVO;
import cn.iocoder.yudao.module.form.controller.admin.data.vo.FormDataPageReqVO;
import cn.iocoder.yudao.module.form.controller.admin.data.vo.FormDataPageVO;
import cn.iocoder.yudao.module.form.dal.dataobject.data.FormDataDO;
import cn.iocoder.yudao.module.form.dal.dataobject.data.FormDataVersionDO;
import cn.iocoder.yudao.module.form.service.data.FormDataService;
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
 * 管理后台 - 表单数据
 *
 * 权限设计：对齐 dtps —— 不使用方法级 @PreAuthorize，模板级权限由业务层权限矩阵控制。
 */
@Tag(name = "管理后台 - 表单数据")
@RestController
@RequestMapping("/form/data")
@Validated
public class FormDataController {

    @Resource
    private FormDataService formDataService;

    @GetMapping("/{formTemplateId}/page")
    @Operation(summary = "获取数据分页列表（动态列 + 动态行）")
    public CommonResult<FormDataPageVO> page(@PathVariable("formTemplateId") String formTemplateId,
                                             @Validated FormDataPageReqVO reqVO) {
        return success(formDataService.pageData(formTemplateId, reqVO));
    }

    @GetMapping("/{formTemplateId}/detail")
    @Operation(summary = "获取数据详情（全部数据字段 + 文案快照）")
    public CommonResult<FormDataDetailVO> detail(@PathVariable("formTemplateId") String formTemplateId,
                                                 @RequestParam("id") Long id) {
        return success(formDataService.getData(formTemplateId, id));
    }

    @GetMapping("/{formTemplateId}/get")
    @Operation(summary = "获取数据行实体（兼容老调用）")
    public CommonResult<FormDataDO> get(@PathVariable("formTemplateId") String formTemplateId,
                                        @RequestParam("id") Long id) {
        return success(formDataService.getDataEntity(formTemplateId, id));
    }

    @PostMapping("/{formTemplateId}/add")
    @Operation(summary = "新增数据行")
    public CommonResult<FormDataDO> add(@PathVariable("formTemplateId") String formTemplateId,
                                        @RequestBody Map<String, Object> data) {
        return success(formDataService.addData(formTemplateId, data));
    }

    @PostMapping("/{formTemplateId}/update")
    @Operation(summary = "编辑数据行")
    public CommonResult<FormDataDO> update(@PathVariable("formTemplateId") String formTemplateId,
                                           @RequestParam("id") Long id,
                                           @RequestBody Map<String, Object> data) {
        return success(formDataService.updateData(formTemplateId, id, data));
    }

    @PostMapping("/{formTemplateId}/change")
    @Operation(summary = "变更数据行")
    public CommonResult<FormDataDO> change(@PathVariable("formTemplateId") String formTemplateId,
                                           @RequestParam("id") Long id,
                                           @RequestBody Map<String, Object> data) {
        return success(formDataService.changeData(formTemplateId, id, data));
    }

    @PostMapping("/{formTemplateId}/submit")
    @Operation(summary = "提交审批")
    public CommonResult<FormDataDO> submit(@PathVariable("formTemplateId") String formTemplateId,
                                           @RequestParam("id") Long id) {
        return success(formDataService.submitData(formTemplateId, id));
    }

    @DeleteMapping("/{formTemplateId}/delete")
    @Operation(summary = "删除数据行")
    public CommonResult<Boolean> delete(@PathVariable("formTemplateId") String formTemplateId,
                                        @RequestParam("id") Long id) {
        return success(formDataService.deleteData(formTemplateId, id));
    }

    @DeleteMapping("/{formTemplateId}/deleteBatch")
    @Operation(summary = "批量删除数据行")
    public CommonResult<Boolean> deleteBatch(@PathVariable("formTemplateId") String formTemplateId,
                                             @RequestParam("ids") String ids) {
        return success(formDataService.deleteDataBatch(formTemplateId, splitLongIds(ids)));
    }

    @GetMapping("/{formTemplateId}/version/list")
    @Operation(summary = "行级版本列表")
    public CommonResult<List<FormDataVersionDO>> versionList(@PathVariable("formTemplateId") String formTemplateId,
                                                             @RequestParam("dataId") Long dataId) {
        return success(formDataService.listDataVersions(dataId));
    }

    @GetMapping("/{formTemplateId}/version/diff")
    @Operation(summary = "行级版本对比")
    public CommonResult<FormDataDiffVO> versionDiff(@PathVariable("formTemplateId") String formTemplateId,
                                                    @RequestParam("dataId") Long dataId,
                                                    @RequestParam("ids") String ids) {
        return success(formDataService.diffDataVersions(dataId, splitLongIds(ids)));
    }

    @GetMapping("/{formTemplateId}/compare")
    @Operation(summary = "数据行对比（2-8 条）")
    public CommonResult<FormDataCompareVO> compare(@PathVariable("formTemplateId") String formTemplateId,
                                                   @RequestParam("ids") String ids) {
        return success(formDataService.compareDataRows(formTemplateId, splitLongIds(ids)));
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
