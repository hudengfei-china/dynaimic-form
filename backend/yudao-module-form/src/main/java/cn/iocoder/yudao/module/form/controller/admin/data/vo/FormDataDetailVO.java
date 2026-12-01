package cn.iocoder.yudao.module.form.controller.admin.data.vo;

import cn.iocoder.yudao.module.form.framework.schema.SchemaField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 表单数据详情（对齐 dtps {@code FormDataDetailVO}）。
 *
 * <p>详情与列表的区别：列定义取<b>全部数据字段</b>（含未勾选「列表显示」的），
 * 并回填当前生效的数据版本快照与显示文案快照。
 *
 * @author 芋道源码
 */
@Data
@Schema(name = "FormDataDetailVO", description = "表单数据详情")
public class FormDataDetailVO {

    @Schema(description = "数据行 ID")
    private Long id;

    @Schema(description = "所属模板 ID")
    private Long formTemplateId;

    @Schema(description = "模板编码")
    private String formCode;

    @Schema(description = "录入时刻模板上线版本 ID")
    private Long formVersionId;

    @Schema(description = "录入时刻上线版本号")
    private String formVersion;

    @Schema(description = "当前生效数据版本 ID")
    private Long dataVersionId;

    @Schema(description = "当前生效数据版本号")
    private Integer dataVerNo;

    @Schema(description = "当前上线版本 ID")
    private Long currentVersionId;

    @Schema(description = "当前上线版本号")
    private String currentVersion;

    @Schema(description = "课题类型：scene / common")
    private String subjectType;

    @Schema(description = "前置信息字段定义（场景库课题 5 项；通用为空）")
    private List<SchemaField> metaFields = new ArrayList<>();

    @Schema(description = "详情字段定义：前置信息 + 全部数据字段")
    private List<SchemaField> columns = new ArrayList<>();

    @Schema(description = "数据本体")
    private Map<String, Object> data = new LinkedHashMap<>();

    @Schema(description = "显示文案快照（键 = 字段 key）")
    private Map<String, String> labels = new LinkedHashMap<>();

    @Schema(description = "创建人姓名")
    private String createBy;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "最后修改人姓名")
    private String updateBy;

    @Schema(description = "最后修改时间")
    private LocalDateTime updateTime;

    @Schema(description = "审批状态")
    private String approvalStatus;

    @Schema(description = "审批意见")
    private String approvalRemark;

    @Schema(description = "审批流程实例 ID")
    private String processInstanceId;
}
