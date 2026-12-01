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
 * 数据行对比 VO（2-8 条数据行按字段矩阵横向对比）。
 *
 * <p>移植自 dtps 的 {@code FormDataCompareVO}：一条数据行 = 矩阵的一列，
 * 每个字段一行；{@code diffFlags} 用「多数表决」标出与多数不同的格子。
 */
@Data
public class FormDataCompareVO {

    @Schema(description = "模板 ID")
    private Long formTemplateId;

    @Schema(description = "模板编码")
    private String formCode;

    @Schema(description = "当前上线版本 ID")
    private Long currentVersionId;

    @Schema(description = "当前上线版本号")
    private String currentVersion;

    @Schema(description = "课题类型：scene / common")
    private String subjectType;

    @Schema(description = "前置信息字段定义（场景库课题 5 项；通用为空）")
    private List<SchemaField> metaFields = new ArrayList<>();

    @Schema(description = "参与对比的字段定义：前置信息 + 上线版本 Schema 全部数据字段")
    private List<SchemaField> columns = new ArrayList<>();

    @Schema(description = "参与对比的数据行元信息（顺序即矩阵列顺序）")
    private List<DataMeta> datas = new ArrayList<>();

    @Schema(description = "按字段逐行对比结果")
    private List<Row> rows = new ArrayList<>();

    @Schema(description = "参与对比的字段总数")
    private Integer totalFields = 0;

    @Schema(description = "存在差异的字段数")
    private Integer diffFields = 0;

    /** 参与对比的一条数据行（矩阵的一列） */
    @Data
    public static class DataMeta {

        @Schema(description = "勾选序号，从 1 开始")
        private Integer index;

        @Schema(description = "数据行 ID")
        private Long id;

        @Schema(description = "列头标题：场景库课题取前置信息「场景名称」，其余取「数据 #序号」")
        private String title;

        @Schema(description = "当前生效的数据版本 ID")
        private Long dataVersionId;

        @Schema(description = "当前生效的数据版本号")
        private Integer dataVerNo;

        @Schema(description = "模板版本号快照")
        private String formVersion;

        @Schema(description = "审批状态")
        private String approvalStatus;

        @Schema(description = "创建人")
        private String createBy;

        @Schema(description = "创建时间")
        private LocalDateTime createTime;

        @Schema(description = "前置信息键值（通用为空 Map）")
        private Map<String, Object> meta = new LinkedHashMap<>();
    }

    /** 单个字段的跨行对比结果 */
    @Data
    public static class Row {

        @Schema(description = "字段 key")
        private String key;

        @Schema(description = "字段显示名")
        private String label;

        @Schema(description = "分组名：前置信息为「场景信息」")
        private String group;

        @Schema(description = "是否为前置信息字段")
        private Boolean meta = false;

        @Schema(description = "各数据行的值（与 datas 顺序一一对应），字典/选项字段已是中文文案")
        private List<String> values = new ArrayList<>();

        @Schema(description = "逐格差异标记（与 values 一一对应）：true = 该格需标红")
        private List<Boolean> diffFlags = new ArrayList<>();

        @Schema(description = "是否存在差异")
        private Boolean changed = false;
    }
}
