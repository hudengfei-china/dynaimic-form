package cn.iocoder.yudao.module.form.dal.dataobject.data;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import cn.iocoder.yudao.framework.tenant.core.aop.TenantIgnore;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 表单数据版本快照 DO
 */
@TableName("form_data_version")
@KeySequence("form_data_version_seq")
@Data
@TenantIgnore // 表单数据不按租户隔离（表无 tenant_id 列），与 form 模块其余 DO 保持一致
public class FormDataVersionDO extends BaseDO {

    // 与 dtps 原实体保持一致：由应用生成雪花 ID，表结构无需 AUTO_INCREMENT
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 数据行 ID */
    private Long dataId;

    /** 模板 ID */
    private Long formTemplateId;

    /** 模板编码快照 */
    private String formCode;

    /** 行级版本号 */
    private Integer verNo;

    /** 新增 / 修改 / 变更 */
    private String changeType;

    /** 完整数据快照 JSON */
    private String snapshotJson;

    /** 字典/选项显示文案 JSON */
    private String labelsJson;

    /** SAVED / APPROVING / APPROVED / REJECTED */
    private String approveStatus;

    /** 审批意见 */
    private String approvalRemark;

    /** 送审流程实例 ID */
    private String processInstanceId;

    /** 提交人 */
    private String submitBy;

    /** 提交时间 */
    private LocalDateTime submitTime;

    /** 终审人 */
    private String approveBy;

    /** 审批结果回写时间 */
    private LocalDateTime approveTime;
}
