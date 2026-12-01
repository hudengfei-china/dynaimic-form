package cn.iocoder.yudao.module.form.dal.dataobject.template;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import cn.iocoder.yudao.framework.tenant.core.aop.TenantIgnore;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.Jackson3TypeHandler;
import lombok.Data;

import java.util.List;

/**
 * 表单模板 DO
 *
 * @author 芋道源码
 */
@TableName(value = "form_template", autoResultMap = true)
@KeySequence("form_template_seq") // 用于 Oracle、PostgreSQL 等数据库的主键自增
@Data
@TenantIgnore // 表单数据不按租户隔离（表无 tenant_id 列），与 form 模块其余 DO 保持一致
public class FormTemplateDO extends BaseDO {

    /**
     * 模板 ID
     */
    // 与 dtps 原实体保持一致：由应用生成雪花 ID，表结构无需 AUTO_INCREMENT
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 表单编码，全局唯一
     */
    private String code;

    /**
     * 模板名称
     */
    private String name;

    /**
     * 分类
     */
    private String category;

    /**
     * 状态
     */
    private String status;

    /**
     * 课题类型：scene 场景库课题 / common 通用
     */
    private String subjectType;

    /**
     * 当前上线版本 ID
     */
    private Long currentVersionId;

    /**
     * 当前上线版本号
     */
    private String currentVersion;

    /**
     * 前端列表路由
     */
    private String route;

    /**
     * API 地址 - 新增
     */
    private String apiAdd;

    /**
     * API 地址 - 编辑
     */
    private String apiEdit;

    /**
     * API 地址 - 详情
     */
    private String apiDetail;

    /**
     * API 地址 - 列表
     */
    private String apiList;

    /**
     * 设计器 conf JSON
     */
    private String conf;

    /**
     * 表单项 JSON 字符串数组
     */
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private List<String> fields;

    /**
     * 【已废弃】旧版结构化 Schema JSON，仅保留历史数据
     */
    private String schemaJson;

    /**
     * 模板说明
     */
    private String description;

    /**
     * 权限矩阵 JSON
     */
    private String permsJson;

    /**
     * BPM 流程定义 key
     */
    private String processDefinitionKey;

    /**
     * 备注
     */
    private String remark;
}
