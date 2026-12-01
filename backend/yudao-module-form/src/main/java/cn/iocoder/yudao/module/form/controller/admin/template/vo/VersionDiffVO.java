package cn.iocoder.yudao.module.form.controller.admin.template.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 模板版本对比结果行（按字段 key 维度）。
 *
 * <p>移植自 dtps 的 {@code VersionDiffVO}。两侧描述都用同一条 {@code describe()} 生成，
 * 因此「描述相同」等价于「字段定义相同」。
 */
@Data
public class VersionDiffVO {

    @Schema(description = "字段 key")
    private String fieldKey;

    @Schema(description = "字段显示名（取新版本，无则取旧版本）")
    private String fieldLabel;

    @Schema(description = "差异类型：新增 / 删除 / 修改 / 未变")
    private String diffType;

    @Schema(description = "旧版本字段描述（新增时为 null）")
    private String beforeDesc;

    @Schema(description = "新版本字段描述（删除时为 null）")
    private String afterDesc;
}
