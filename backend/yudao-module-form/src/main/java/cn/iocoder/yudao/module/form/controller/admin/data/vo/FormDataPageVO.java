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
 * 表单数据分页结果 —— 动态列 + 动态行（对齐 dtps {@code FormDataPageVO}）。
 *
 * <p>列定义由后端按「模板上线版本」的 Schema 现算，前端不再自己拉一次模板 schema 再拼，
 * 也不会因为草稿与上线版本不一致而展示出没有数据的列。
 *
 * @author 芋道源码
 */
@Data
@Schema(name = "FormDataPageVO", description = "表单数据分页（动态列）")
public class FormDataPageVO {

    @Schema(description = "所属模板 ID")
    private Long formTemplateId;

    @Schema(description = "模板编码（冗余回显）")
    private String formCode;

    @Schema(description = "当前上线版本 ID：列定义按这份版本解析")
    private Long currentVersionId;

    @Schema(description = "当前上线版本号；模板未上线时为 null（列取自草稿，仅查看）")
    private String currentVersion;

    @Schema(description = "课题类型：scene 场景库课题 / common 通用")
    private String subjectType;

    @Schema(description = "前置信息字段定义（场景库课题 5 项；通用为空列表）。已按同序拼在 columns 最前")
    private List<SchemaField> metaFields = new ArrayList<>();

    @Schema(description = "动态列定义：前置信息在最前，其后是上线版本中 inList=true 且非布局控件的字段")
    private List<SchemaField> columns = new ArrayList<>();

    @Schema(description = "数据行")
    private List<Row> rows = new ArrayList<>();

    @Schema(description = "总条数")
    private long total;

    @Schema(description = "页码")
    private long pageNo;

    @Schema(description = "每页条数")
    private long pageSize;

    /**
     * 单行数据。
     */
    @Data
    @Schema(name = "FormDataPageVO.Row", description = "表单数据行")
    public static class Row {

        @Schema(description = "数据行 ID")
        private Long id;

        @Schema(description = "所属模板 ID")
        private Long formTemplateId;

        @Schema(description = "录入时刻模板上线版本 ID")
        private Long formVersionId;

        @Schema(description = "录入时刻上线版本号（仅供展示）")
        private String formVersion;

        @Schema(description = "当前生效数据版本 ID")
        private Long dataVersionId;

        @Schema(description = "当前生效数据版本号，仅供展示")
        private Integer dataVerNo;

        @Schema(description = "数据本体：键 = Schema 字段 key（历史行旧键原样保留）")
        private Map<String, Object> data = new LinkedHashMap<>();

        @Schema(description = "显示文案：只含字典控件与带内联 options 的字段，多值按「、」连接")
        private Map<String, String> labels = new LinkedHashMap<>();

        @Schema(description = "审批状态：SAVED / APPROVING / APPROVED / REJECTED")
        private String approvalStatus;

        @Schema(description = "最近一次审批意见")
        private String approvalRemark;

        @Schema(description = "负责人（创建人姓名）")
        private String createBy;

        @Schema(description = "创建日期")
        private LocalDateTime createTime;
    }
}
