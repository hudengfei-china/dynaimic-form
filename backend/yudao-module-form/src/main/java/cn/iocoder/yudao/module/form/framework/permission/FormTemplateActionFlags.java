package cn.iocoder.yudao.module.form.framework.permission;

/**
 * 当前用户在某表单模板上的动作权限位。
 *
 * <p>与 dtps 的 {@code boolean[]{view, add, edit, delete}} 等价，改成 record 只是为了
 * 调用处能写 {@code flags.canEdit()} 而不是 {@code flags[1]}，避免下标错位。
 *
 * @param view   可查看（列表可见 / 详情可读）
 * @param add    可新增数据
 * @param edit   可编辑、变更、提交审批
 * @param delete 可删除数据
 * @author 芋道源码
 */
public record FormTemplateActionFlags(boolean view, boolean add, boolean edit, boolean delete) {

    /** 全部放开：模板未配置任何授权记录时的默认值 */
    public static final FormTemplateActionFlags ALL = new FormTemplateActionFlags(true, true, true, true);

    /** 全部禁止 */
    public static final FormTemplateActionFlags NONE = new FormTemplateActionFlags(false, false, false, false);
}
