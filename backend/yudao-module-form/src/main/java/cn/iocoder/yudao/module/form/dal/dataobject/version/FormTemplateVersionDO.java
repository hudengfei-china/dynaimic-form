package cn.iocoder.yudao.module.form.dal.dataobject.version;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import cn.iocoder.yudao.framework.tenant.core.aop.TenantIgnore;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.Jackson3TypeHandler;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 表单模板版本 DO
 *
 * @author 芋道源码
 */
@TableName(value = "form_template_version", autoResultMap = true)
@KeySequence("form_template_version_seq") // 用于 Oracle、PostgreSQL 等数据库的主键自增
@Data
@TenantIgnore // 表单数据不按租户隔离（表无 tenant_id 列），与 form 模块其余 DO 保持一致
public class FormTemplateVersionDO extends BaseDO {

    /**
     * 版本 ID
     */
    // 与 dtps 原实体保持一致：由应用生成雪花 ID，表结构无需 AUTO_INCREMENT
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 模板 ID
     */
    private Long templateId;

    /**
     * 模板编码
     */
    private String templateCode;

    /**
     * 版本号
     */
    private String version;

    /**
     * 状态
     */
    private String status;

    /**
     * 版本描述
     */
    private String description;

    /**
     * 变更说明
     */
    private String changeLog;

    /**
     * 字段数量
     */
    private Integer fieldCount;

    /**
     * 本版本设计器 conf 快照
     */
    private String conf;

    /**
     * 本版本表单项快照
     */
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private List<String> fields;

    /**
     * 【已废弃】旧版结构化 Schema JSON
     */
    private String schemaJson;

    /**
     * 本版本的路由/接口快照
     */
    private String addressJson;

    /**
     * 发布时间
     */
    private LocalDateTime publishTime;

    /**
     * 发布人
     */
    private String publishBy;

    /**
     * bpm 流程实例 ID
     */
    private String processInstanceId;

}
