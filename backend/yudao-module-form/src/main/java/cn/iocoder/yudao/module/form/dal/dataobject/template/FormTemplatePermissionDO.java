package cn.iocoder.yudao.module.form.dal.dataobject.template;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import cn.iocoder.yudao.framework.tenant.core.aop.TenantIgnore;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 表单模板角色权限 DO（表 {@code form_template_permission}）
 *
 * <p>一行 = 「某模板 × 某角色」的一条授权，与 dtps 的 {@code FormTemplatePermission} 一一对应。
 *
 * <p>规则（对齐 dtps）：
 * <ul>
 *   <li>模板<b>没有任何授权记录</b> → 视为「未配置权限」，所有登录用户可见、可增删改。
 *       新模板刚建出来还没配权限时若默认不可见，创建人自己也看不见，属于自锁。</li>
 *   <li>模板<b>有授权记录</b> → 当前用户至少要有一个角色在该模板上命中对应动作位。</li>
 *   <li>多角色命中时按<b>并集</b>处理（任一角色为 1 即允许）。</li>
 *   <li>{@code super_admin} 角色恒放行，避免管理员把自己锁在门外。</li>
 * </ul>
 *
 * <p>数据库列是 {@code BIT(1)}，因此这里用 {@link Boolean} 承载，与 yudao 其它
 * {@code deleted}/{@code visible} 列的类型策略保持一致。
 *
 * @author 芋道源码
 */
@TableName("form_template_permission")
@Data
@TenantIgnore // 与 form 模块其余 DO 一致：表无 tenant_id 列，不按租户隔离
public class FormTemplatePermissionDO extends BaseDO {

    /**
     * 主键
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 所属模板 ID
     */
    private Long templateId;

    /**
     * 角色编码（对应 system_role.code）
     */
    private String roleCode;

    /**
     * 是否可查看
     */
    private Boolean canView;

    /**
     * 是否可新增
     */
    private Boolean canAdd;

    /**
     * 是否可编辑
     */
    private Boolean canEdit;

    /**
     * 是否可删除
     */
    private Boolean canDelete;
}
