package cn.iocoder.yudao.module.form.controller.admin.template.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 地址连通测试结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UrlProbeResult {

    @Schema(description = "是否可达（拿到任意 HTTP 响应即视为可达）")
    private Boolean reachable;

    @Schema(description = "HTTP 状态码，未拿到响应时为 -1")
    private Integer status;

    @Schema(description = "耗时（毫秒）")
    private Long costMs;

    @Schema(description = "实际探测的完整地址")
    private String targetUrl;

    @Schema(description = "说明文案")
    private String message;
}
