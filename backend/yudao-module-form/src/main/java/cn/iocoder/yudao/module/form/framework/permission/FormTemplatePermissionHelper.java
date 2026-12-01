package cn.iocoder.yudao.module.form.framework.permission;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.form.dal.dataobject.template.FormTemplateDO;
import cn.iocoder.yudao.module.form.dal.dataobject.template.FormTemplatePermissionDO;
import cn.iocoder.yudao.module.form.dal.mysql.template.FormTemplateMapper;
import cn.iocoder.yudao.module.form.dal.mysql.template.FormTemplatePermissionMapper;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.RoleDO;
import cn.iocoder.yudao.module.system.service.permission.PermissionService;
import cn.iocoder.yudao.module.system.service.permission.RoleService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 表单模板级权限矩阵（对齐 dtps 的 {@code resolveActionFlags} + {@code appendViewPermissionFilter}）。
 *
 * <p>为什么需要它：表单设计器模块<b>不使用</b> {@code @PreAuthorize}（dtps 同样不使用），
 * 菜单权限标识只控制前端按钮显隐，真正的数据边界靠「模板 × 角色」矩阵在业务层拦。
 * 如果只去掉注解而不补这一层，任何登录用户都能读写全部模板 —— 这就是权限真空。
 *
 * <p>规则见 {@link FormTemplatePermissionDO} 类注释；汇总一句：
 * <b>无记录即放开，有记录按当前用户角色取并集，super_admin 恒放行。</b>
 *
 * @author 芋道源码
 */
@Slf4j
@Component
public class FormTemplatePermissionHelper {

    /** yudao 内置超级管理员角色编码 */
    public static final String SUPER_ADMIN_ROLE_CODE = "super_admin";

    @Resource
    private FormTemplatePermissionMapper permissionMapper;
    @Resource
    private FormTemplateMapper formTemplateMapper;
    @Resource
    private PermissionService permissionService;
    @Resource
    private RoleService roleService;

    /**
     * 当前登录用户的角色编码集合；未登录 / 无角色时返回空集合（不是 null）。
     *
     * <p>「用户 → 角色 ID → 角色编码」的换算属于 system 域知识，这里只做编排：
     * {@link PermissionService#getUserRoleIdListByUserId(Long)} 取角色 ID，
     * {@link RoleService#getRoleList(java.util.Collection)} 取编码。
     */
    public Set<String> currentRoleCodes() {
        Long userId = SecurityFrameworkUtils.getLoginUserId();
        if (userId == null) {
            return Collections.emptySet();
        }
        try {
            Set<Long> roleIds = permissionService.getUserRoleIdListByUserId(userId);
            if (CollUtil.isEmpty(roleIds)) {
                return Collections.emptySet();
            }
            List<RoleDO> roles = roleService.getRoleList(roleIds);
            if (CollUtil.isEmpty(roles)) {
                return Collections.emptySet();
            }
            return roles.stream()
                    .map(RoleDO::getCode)
                    .filter(StrUtil::isNotBlank)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        } catch (Exception e) {
            // 权限数据异常不能把业务接口打成 500：退化为「无角色」，只命中未配置权限的模板
            log.warn("[currentRoleCodes] 解析当前用户角色失败，按无角色处理：userId={}", userId, e);
            return Collections.emptySet();
        }
    }

    /**
     * 求当前用户在某模板上的动作权限位。
     *
     * @param templateId 模板 ID
     */
    public FormTemplateActionFlags resolve(Long templateId) {
        if (templateId == null) {
            return FormTemplateActionFlags.NONE;
        }
        List<FormTemplatePermissionDO> rows = permissionMapper.selectListByTemplateId(templateId);
        if (CollUtil.isEmpty(rows)) {
            // 兼容升级前只写了 form_template.perms_json 的存量模板：一次性读出来参与判定，
            // 下次在权限弹窗保存时会自动落到 form_template_permission 表
            rows = loadLegacyPerms(templateId);
        }
        return resolve(rows, currentRoleCodes());
    }

    /** 读旧版 {@code form_template.perms_json}（升级前存量数据；没有则返回空列表） */
    private List<FormTemplatePermissionDO> loadLegacyPerms(Long templateId) {
        FormTemplateDO template = formTemplateMapper.selectById(templateId);
        if (template == null || StrUtil.isBlank(template.getPermsJson())) {
            return List.of();
        }
        try {
            JsonNode array = JsonUtils.parseTree(template.getPermsJson());
            if (array == null || !array.isArray()) {
                return List.of();
            }
            List<FormTemplatePermissionDO> rows = new ArrayList<>(array.size());
            for (JsonNode node : array) {
                if (node == null || !node.isObject()) {
                    continue;
                }
                String roleCode = node.path("roleCode").asText(null);
                if (StrUtil.isBlank(roleCode)) {
                    continue;
                }
                FormTemplatePermissionDO row = new FormTemplatePermissionDO();
                row.setTemplateId(templateId);
                row.setRoleCode(roleCode);
                row.setCanView(node.path("canView").asInt(0) == 1);
                row.setCanAdd(node.path("canAdd").asInt(0) == 1);
                row.setCanEdit(node.path("canEdit").asInt(0) == 1);
                row.setCanDelete(node.path("canDelete").asInt(0) == 1);
                rows.add(row);
            }
            return rows;
        } catch (Exception e) {
            log.warn("[loadLegacyPerms] perms_json 解析失败，按无权限记录处理：templateId={}", templateId, e);
            return List.of();
        }
    }

    /**
     * 批量求权限位（列表页用，避免逐行查库）。
     *
     * @param permsByTemplateId 模板 ID → 该模板的授权记录
     * @param roleCodes         当前用户角色编码
     */
    public FormTemplateActionFlags resolve(List<FormTemplatePermissionDO> perms, Set<String> roleCodes) {
        // 无记录 = 未配置权限 → 全部放开（与「无记录即可见」保持一致）
        if (CollUtil.isEmpty(perms)) {
            return FormTemplateActionFlags.ALL;
        }
        // 超管恒放行：否则管理员给某模板配了普通角色权限后，会把自己锁在门外
        if (roleCodes != null && roleCodes.contains(SUPER_ADMIN_ROLE_CODE)) {
            return FormTemplateActionFlags.ALL;
        }
        boolean view = false;
        boolean add = false;
        boolean edit = false;
        boolean delete = false;
        Set<String> codes = roleCodes == null ? Collections.emptySet() : roleCodes;
        for (FormTemplatePermissionDO p : perms) {
            if (p == null || !codes.contains(p.getRoleCode())) {
                continue;
            }
            view |= Boolean.TRUE.equals(p.getCanView());
            add |= Boolean.TRUE.equals(p.getCanAdd());
            edit |= Boolean.TRUE.equals(p.getCanEdit());
            delete |= Boolean.TRUE.equals(p.getCanDelete());
        }
        return new FormTemplateActionFlags(view, add, edit, delete);
    }

    /**
     * 把「查看权限」过滤下推到 SQL（列表分页必须下推，否则 total 偏大、翻页出现空页）。
     *
     * <p>等价 SQL：
     * <pre>
     *   where (
     *     not exists (select 1 from form_template_permission p
     *                 where p.template_id = form_template.id and p.deleted = 0)
     *     or exists (select 1 from form_template_permission p
     *                where p.template_id = form_template.id and p.deleted = 0
     *                  and p.can_view = 1 and p.role_code in (?, ?, ...))
     *   )
     * </pre>
     *
     * <p>注意：MyBatis-Plus 的 {@code exists(sql, values...)} 不是 JDBC 的 {@code ?} 语义，
     * SQL 里必须出现 {@code {0}}/{@code {1}}… 占位符（替换后仍是预编译参数，无注入风险）。
     */
    public <T> void applyViewFilter(LambdaQueryWrapperX<T> wrapper, String templateTableColumn) {
        Set<String> roleCodes = currentRoleCodes();
        // 超管不参与过滤：他能看到全部模板，无需为分页构造子查询
        if (roleCodes.contains(SUPER_ADMIN_ROLE_CODE)) {
            return;
        }
        String column = StrUtil.blankToDefault(templateTableColumn, "form_template.id");
        String noPermissionSql = "select 1 from form_template_permission p "
                + "where p.template_id = " + column + " and p.deleted = 0";
        if (roleCodes.isEmpty()) {
            wrapper.notExists(true, noPermissionSql);
            return;
        }
        StringBuilder placeholders = new StringBuilder();
        int idx = 0;
        for (String ignored : roleCodes) {
            if (idx > 0) {
                placeholders.append(',');
            }
            placeholders.append('{').append(idx++).append('}');
        }
        String viewedSql = "select 1 from form_template_permission p "
                + "where p.template_id = " + column + " and p.deleted = 0 "
                + "and p.can_view = 1 and p.role_code in (" + placeholders + ")";
        wrapper.and(w -> w.notExists(true, noPermissionSql)
                .or()
                .exists(true, viewedSql, roleCodes.toArray()));
    }
}
