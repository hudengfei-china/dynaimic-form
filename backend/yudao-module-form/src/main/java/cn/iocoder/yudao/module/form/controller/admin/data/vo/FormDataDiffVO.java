package cn.iocoder.yudao.module.form.controller.admin.data.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 行级版本对比 VO（同一条数据行的 2-8 个历史版本横向对比）。
 *
 * <p>移植自 dtps 的 {@code FormDataDiffVO}：{@code versions} 是列元信息，
 * {@code rows} 是「字段 → 各版本取值」的矩阵。为兼容既有前端，
 * 每个版本同时带上 {@code data}（完整快照）与 {@code labels}（展示文案）。
 */
@Data
public class FormDataDiffVO {

    @Schema(description = "参与对比的版本元信息（顺序即矩阵列顺序）")
    private List<VersionMeta> versions = new ArrayList<>();

    @Schema(description = "按字段逐版本对比结果")
    private List<Row> rows = new ArrayList<>();

    @Schema(description = "参与对比的字段总数")
    private Integer totalFields = 0;

    @Schema(description = "存在差异的字段数")
    private Integer diffFields = 0;

    /** 参与对比的版本元信息 */
    @Data
    public static class VersionMeta {

        @Schema(description = "版本 ID")
        private Long id;

        @Schema(description = "行级版本号")
        private Integer verNo;

        @Schema(description = "变更类型：新增 / 修改 / 变更")
        private String changeType;

        @Schema(description = "审批状态")
        private String approveStatus;

        @Schema(description = "操作人")
        private String createBy;

        @Schema(description = "操作时间")
        private LocalDateTime createTime;

        @Schema(description = "完整数据快照（键 = 字段 key）")
        private Map<String, Object> data = new LinkedHashMap<>();

        @Schema(description = "展示文案（键 = 字段 key，值 = 字典翻译后的文案）")
        private Map<String, String> labels = new LinkedHashMap<>();
    }

    /** 单字段的跨版本对比结果 */
    @Data
    public static class Row {

        @Schema(description = "字段 key")
        private String key;

        @Schema(description = "字段显示名")
        private String label;

        @Schema(description = "各版本的值（与 versions 顺序一一对应），字典/选项字段已是中文文案")
        private List<String> values = new ArrayList<>();

        @Schema(description = "是否存在差异")
        private Boolean changed = false;
    }
}
