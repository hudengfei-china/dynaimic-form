package cn.iocoder.yudao.module.form.controller.admin.version;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.form.controller.admin.template.vo.FormSchemaVO;
import cn.iocoder.yudao.module.form.dal.dataobject.version.FormTemplateVersionDO;
import cn.iocoder.yudao.module.form.service.version.FormTemplateVersionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - 表单模板版本
 *
 * 权限设计：对齐 dtps —— 不使用方法级 @PreAuthorize，模板级权限由业务层权限矩阵控制。
 */
@Tag(name = "管理后台 - 表单模板版本")
@RestController
@RequestMapping("/form/version")
public class FormTemplateVersionController {

    @Resource
    private FormTemplateVersionService formTemplateVersionService;

    @GetMapping("/list")
    @Operation(summary = "获取模板版本列表")
    public CommonResult<List<FormTemplateVersionDO>> getVersionList(@RequestParam("templateId") Long templateId) {
        return success(formTemplateVersionService.getVersionList(templateId));
    }

    @GetMapping("/get")
    @Operation(summary = "获取模板版本")
    public CommonResult<FormTemplateVersionDO> getVersion(@RequestParam("id") Long id) {
        return success(formTemplateVersionService.getVersion(id));
    }

    @PostMapping("/create")
    @Operation(summary = "创建新版本")
    public CommonResult<Long> createVersion(@RequestParam("templateId") Long templateId,
                                            @RequestParam(value = "description", required = false) String description) {
        return success(formTemplateVersionService.createVersion(templateId, description));
    }

    @PutMapping("/update-schema")
    @Operation(summary = "更新版本 schema")
    public CommonResult<Boolean> updateSchema(@RequestParam("versionId") Long versionId,
                                              @RequestParam("schemaJson") String schemaJson) {
        // 兼容老调用：只传 schemaJson 时，把它同时当作 conf 落库（conf 才是设计器唯一事实来源）
        formTemplateVersionService.saveVersionSchema(versionId, schemaJson, null);
        return success(true);
    }

    @GetMapping("/get/schema")
    @Operation(summary = "加载指定版本的设计器画布（dtps 路径）")
    public CommonResult<FormSchemaVO> getVersionSchema(@RequestParam("versionId") Long versionId) {
        FormTemplateVersionDO version = formTemplateVersionService.getVersion(versionId);
        FormSchemaVO respVO = new FormSchemaVO();
        if (version != null) {
            respVO.setId(version.getId());
            respVO.setName(version.getVersion());
            respVO.setConf(version.getConf());
            respVO.setFields(version.getFields());
        }
        return success(respVO);
    }

    @PostMapping("/save/schema")
    @Operation(summary = "保存指定版本的设计器画布（dtps 路径）")
    public CommonResult<Boolean> saveVersionSchema(@RequestParam("versionId") Long versionId,
                                                   @RequestBody FormSchemaVO reqVO) {
        formTemplateVersionService.saveVersionSchema(versionId, reqVO.getConf(), reqVO.getFields());
        return success(true);
    }

    @PutMapping("/update-address")
    @Operation(summary = "更新版本地址配置")
    public CommonResult<Boolean> updateAddress(@RequestParam("versionId") Long versionId,
                                               @RequestParam("addressJson") String addressJson) {
        formTemplateVersionService.updateVersionAddress(versionId, addressJson);
        return success(true);
    }

    @PostMapping("/submit-publish")
    @Operation(summary = "提交版本发布审批")
    public CommonResult<Long> submitPublish(@RequestParam("versionId") Long versionId) {
        return success(formTemplateVersionService.submitPublish(versionId));
    }

    @PostMapping("/publish")
    @Operation(summary = "审批通过后发布版本")
    public CommonResult<Boolean> publish(@RequestParam("versionId") Long versionId) {
        formTemplateVersionService.publish(versionId);
        return success(true);
    }

    @PostMapping("/reject")
    @Operation(summary = "审批驳回版本")
    public CommonResult<Boolean> reject(@RequestParam("versionId") Long versionId) {
        formTemplateVersionService.reject(versionId);
        return success(true);
    }
}
