package cn.iocoder.yudao.module.form.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * 表单错误码枚举类
 * <p>
 * 表单系统，使用 1-030-xxx-xxx 段
 */
public interface ErrorCodeConstants {

    // ========== 表单模板 1-030-001-000 ==========
    ErrorCode FORM_TEMPLATE_CODE_DUPLICATE = new ErrorCode(1_030_001_000, "表单编码【{}】已存在");
    ErrorCode FORM_TEMPLATE_NOT_EXISTS = new ErrorCode(1_030_001_001, "表单模板不存在");
    ErrorCode FORM_TEMPLATE_CODE_CANNOT_UPDATE = new ErrorCode(1_030_001_002, "表单编码不允许修改");
    ErrorCode FORM_TEMPLATE_NO_PUBLISHED_VERSION = new ErrorCode(1_030_001_003, "表单模板尚未发布上线");
    ErrorCode FORM_TEMPLATE_CODE_INVALID = new ErrorCode(1_030_001_004, "表单编码格式不正确");
    ErrorCode FORM_TEMPLATE_SCHEMA_INVALID = new ErrorCode(1_030_001_005, "表单设计配置不合法：{}");
    ErrorCode FORM_TEMPLATE_PERM_INVALID = new ErrorCode(1_030_001_006, "权限矩阵数据不合法");
    ErrorCode FORM_TEMPLATE_PERM_DUPLICATE_ROLE = new ErrorCode(1_030_001_007, "角色【{}】重复授权，请检查提交内容");
    ErrorCode FORM_TEMPLATE_NO_VIEW_PERMISSION = new ErrorCode(1_030_001_008, "没有该表单模板的查看权限");
    ErrorCode FORM_TEMPLATE_NO_ADD_PERMISSION = new ErrorCode(1_030_001_009, "没有该表单模板的新增权限");
    ErrorCode FORM_TEMPLATE_NO_EDIT_PERMISSION = new ErrorCode(1_030_001_010, "没有该表单模板的编辑权限");
    ErrorCode FORM_TEMPLATE_NO_DELETE_PERMISSION = new ErrorCode(1_030_001_011, "没有该表单模板的删除权限");

    // ========== 表单版本 1-030-002-000 ==========
    ErrorCode FORM_VERSION_NOT_EXISTS = new ErrorCode(1_030_002_000, "表单版本不存在");
    ErrorCode FORM_VERSION_CANNOT_EDIT = new ErrorCode(1_030_002_001, "当前版本状态为【{}】，无法编辑");

    // ========== 表单数据 1-030-003-000 ==========
    ErrorCode FORM_DATA_NOT_EXISTS = new ErrorCode(1_030_003_000, "表单数据不存在");
    ErrorCode FORM_DATA_STATUS_NOT_ALLOW = new ErrorCode(1_030_003_001, "当前数据状态不允许该操作");
    ErrorCode FORM_DATA_COMPARE_RANGE = new ErrorCode(1_030_003_002, "数据对比必须且只能勾选 2-8 条数据");
    ErrorCode FORM_DATA_COMPARE_DUPLICATE = new ErrorCode(1_030_003_003, "数据对比的勾选项有重复");
    ErrorCode FORM_DATA_NOT_BELONG_TEMPLATE = new ErrorCode(1_030_003_004, "数据行不属于该模板");

    // ========== 表单字典 1-030-004-000 ==========
    ErrorCode FORM_DICT_NOT_EXISTS = new ErrorCode(1_030_004_000, "表单字典不存在");
    ErrorCode FORM_DICT_CODE_DUPLICATE = new ErrorCode(1_030_004_001, "字典编码已存在");
    ErrorCode FORM_DICT_ITEM_NOT_EXISTS = new ErrorCode(1_030_004_002, "字典项不存在");
    ErrorCode FORM_DICT_ITEM_VALUE_DUPLICATE = new ErrorCode(1_030_004_003, "字典数据值已存在");
    ErrorCode FORM_DICT_IN_USE = new ErrorCode(1_030_004_004, "字典【{}】已被表单模板或版本引用，无法删除或改码");
    ErrorCode FORM_DICT_ITEM_IN_USE = new ErrorCode(1_030_004_005, "字典项【{}】已被表单配置引用，无法删除");
    ErrorCode FORM_DICT_CODE_INVALID = new ErrorCode(1_030_004_006, "字典编码只能由字母、数字、下划线组成，且以字母开头");
}
