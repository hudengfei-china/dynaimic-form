package cn.iocoder.yudao.module.form.dal.dataobject.data;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import cn.iocoder.yudao.framework.tenant.core.aop.TenantIgnore;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 表单数据行 DO
 */
@TableName("form_data")
@KeySequence("form_data_seq")
@Data
@TenantIgnore // 表单数据不按租户隔离（表无 tenant_id 列），与 form 模块其余 DO 保持一致
public class FormDataDO extends BaseDO {

    // 与 dtps 原实体保持一致：由应用生成雪花 ID，表结构无需 AUTO_INCREMENT
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 模板编码冗余 */
    private String formCode;

    /** 模板 ID */
    private Long formTemplateId;

    /** 录入时模板版本 ID */
    private Long formVersionId;

    /** 录入时模板版本号，仅展示 */
    private String formVersion;

    /** 当前的数据本体 JSON */
    private String dataJson;

    /** 最新版本快照 ID */
    private Long dataVersionId;

    /** 最新数据版本号，仅展示 */
    private Integer dataVerNo;

    /** SAVED / APPROVING / APPROVED / REJECTED */
    private String approvalStatus;

    /** 最近一次审批流程实例 ID */
    private String processInstanceId;

    /** 最近一次审批意见 */
    private String approvalRemark;
}
