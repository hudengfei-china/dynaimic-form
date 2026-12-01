package cn.iocoder.yudao.module.form.controller.admin.template;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.form.controller.admin.template.vo.*;
import cn.iocoder.yudao.module.form.dal.dataobject.template.FormTemplateDO;
import cn.iocoder.yudao.module.form.service.template.FormTemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 管理后台 - 表单模板
 *
 * 权限设计：对齐 dtps —— 表单设计器模块不使用方法级 @PreAuthorize，
 * 模板级权限由业务层权限矩阵（form_template_permission）控制，菜单权限标识仅用于前端按钮显示。
 *
 * @author 芋道源码
 */
@Tag(name = "管理后台 - 表单模板")
@RestController
@RequestMapping("/form/template")
@Validated
public class FormTemplateController {

    @Resource
    private FormTemplateService formTemplateService;

    @PostMapping("/create")
    @Operation(summary = "创建表单模板")
    public CommonResult<Long> createTemplate(@Valid @RequestBody FormTemplateSaveReqVO createReqVO) {
        return success(formTemplateService.createTemplate(createReqVO));
    }

    @PutMapping("/update")
    @Operation(summary = "修改表单模板")
    public CommonResult<Boolean> updateTemplate(@Valid @RequestBody FormTemplateSaveReqVO updateReqVO) {
        formTemplateService.updateTemplate(updateReqVO);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除表单模板")
    @Parameter(name = "id", description = "模板 ID", required = true)
    public CommonResult<Boolean> deleteTemplate(@RequestParam("id") Long id) {
        formTemplateService.deleteTemplate(id);
        return success(true);
    }

    @DeleteMapping("/delete-list")
    @Operation(summary = "批量删除表单模板")
    @Parameter(name = "ids", description = "模板 ID 列表", required = true)
    public CommonResult<Boolean> deleteTemplateList(@RequestParam("ids") List<Long> ids) {
        formTemplateService.deleteTemplateList(ids);
        return success(true);
    }

    @GetMapping("/get")
    @Operation(summary = "获取表单模板")
    @Parameter(name = "id", description = "模板 ID", required = true)
    public CommonResult<FormTemplateRespVO> getTemplate(@RequestParam("id") Long id) {
        return success(formTemplateService.getTemplateVO(id));
    }

    @GetMapping("/get-by-code")
    @Operation(summary = "按编码获取表单模板")
    @Parameter(name = "code", description = "表单编码", required = true)
    public CommonResult<FormTemplateRespVO> getTemplateByCode(@RequestParam("code") String code) {
        return success(formTemplateService.getTemplateVOByCode(code));
    }

    @GetMapping("/page")
    @Operation(summary = "获取表单模板分页列表")
    public CommonResult<PageResult<FormTemplateListVO>> getTemplatePage(@Valid FormTemplatePageReqVO pageReqVO) {
        return success(formTemplateService.getTemplatePage(pageReqVO));
    }

    @GetMapping("/list-all-simple")
    @Operation(summary = "获取全部表单模板列表")
    public CommonResult<List<FormTemplateRespVO>> getTemplateList() {
        return success(formTemplateService.getTemplateVOList());
    }

    @PostMapping("/copy")
    @Operation(summary = "复制表单模板")
    public CommonResult<Long> copyTemplate(@Valid @RequestBody FormTemplateCopyReqVO copyReqVO) {
        return success(formTemplateService.copyTemplate(copyReqVO));
    }

    // PUT 为主（yudao 惯例）；同时兼容 POST，避免调用方按 REST 习惯写成 POST 时收到 405
    @RequestMapping(value = "/update-schema", method = {RequestMethod.PUT, RequestMethod.POST})
    @Operation(summary = "更新表单模板 schema")
    public CommonResult<Boolean> updateTemplateSchema(@Valid @RequestBody FormTemplateSchemaReqVO updateReqVO) {
        formTemplateService.updateTemplateSchema(updateReqVO);
        return success(true);
    }

    @PutMapping("/update-address")
    @Operation(summary = "更新表单模板配置地址")
    public CommonResult<Boolean> updateTemplateAddress(@Valid @RequestBody FormTemplateAddressReqVO updateReqVO) {
        formTemplateService.updateTemplateAddress(updateReqVO);
        return success(true);
    }

    @PutMapping("/update-perms")
    @Operation(summary = "更新表单模板权限矩阵")
    public CommonResult<Boolean> updateTemplatePerms(@Valid @RequestBody FormTemplatePermsReqVO updateReqVO) {
        formTemplateService.updateTemplatePerms(updateReqVO);
        return success(true);
    }

    @GetMapping("/permission/list")
    @Operation(summary = "读取表单模板权限矩阵")
    @Parameter(name = "id", description = "模板 ID（兼容 dtps 的 templateId 参数名）")
    public CommonResult<List<FormTemplatePermission>> getPermissionList(
            @RequestParam(value = "id", required = false) Long id,
            @RequestParam(value = "templateId", required = false) Long templateId) {
        return success(formTemplateService.getTemplatePermissionList(templateId != null ? templateId : id));
    }

    @PostMapping("/permission/save")
    @Operation(summary = "覆盖式保存表单模板权限矩阵（对齐 dtps）")
    public CommonResult<Boolean> savePermissionList(
            @RequestParam(value = "templateId", required = false) Long templateId,
            @RequestParam(value = "id", required = false) Long id,
            @RequestBody(required = false) List<FormTemplatePermission> permissions) {
        formTemplateService.saveTemplatePermissions(templateId != null ? templateId : id,
                permissions == null ? List.of() : permissions);
        return success(true);
    }

    // ==================== dtps 风格 schema 路径别名 ====================
    // 当前项目主路径是 /get + /update-schema（yudao 惯例）；
    // 这里补上 dtps 文档里的 /get/schema 与 /save/schema，便于按 dtps 契约直接对接。

    @GetMapping("/get/schema")
    @Operation(summary = "加载模板设计器草稿 schema（dtps 路径）")
    @Parameter(name = "id", description = "模板 ID", required = true)
    public CommonResult<FormSchemaVO> getTemplateSchema(@RequestParam("id") Long id) {
        FormTemplateDO template = formTemplateService.getTemplate(id);
        FormSchemaVO respVO = new FormSchemaVO();
        respVO.setId(id);
        respVO.setName(template == null ? null : template.getName());
        respVO.setConf(template == null ? null : template.getConf());
        respVO.setFields(template == null ? null : template.getFields());
        return success(respVO);
    }

    @PostMapping("/save/schema")
    @Operation(summary = "保存模板设计器草稿 schema（dtps 路径）")
    public CommonResult<Boolean> saveTemplateSchema(@RequestBody FormSchemaVO reqVO) {
        FormTemplateSchemaReqVO schemaReqVO = new FormTemplateSchemaReqVO();
        schemaReqVO.setId(reqVO.getId());
        schemaReqVO.setConf(reqVO.getConf());
        schemaReqVO.setFields(reqVO.getFields());
        schemaReqVO.setSchemaJson(reqVO.getConf());
        formTemplateService.updateTemplateSchema(schemaReqVO);
        return success(true);
    }

    @GetMapping("/version/diff")
    @Operation(summary = "模板版本对比")
    @Parameter(name = "versionIdA", description = "旧版本 ID", required = true)
    @Parameter(name = "versionIdB", description = "新版本 ID", required = true)
    public CommonResult<List<VersionDiffVO>> versionDiff(@RequestParam("versionIdA") Long versionIdA,
                                                         @RequestParam("versionIdB") Long versionIdB) {
        return success(formTemplateService.diffVersions(versionIdA, versionIdB));
    }

    @GetMapping("/connectTest")
    @Operation(summary = "地址连通测试")
    @Parameter(name = "url", description = "待探测的 http/https 地址", required = true)
    public CommonResult<UrlProbeResult> connectTest(@RequestParam("url") String url) {
        return success(formTemplateService.connectTest(url));
    }

}
