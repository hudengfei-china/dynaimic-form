package cn.iocoder.yudao.module.form.framework.util;

import cn.hutool.core.util.StrUtil;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * 地址连通探测工具（「配置地址」弹窗的连通测试按钮用）。
 *
 * <p>移植自 dtps 的 {@code UrlProbeUtil}，只保留核心能力：给定 http/https 地址，
 * 用一次 HEAD（不支持时降级 GET）请求判断是否可达，并回传状态码与耗时。
 *
 * <p>安全约束：只允许 http / https 协议，禁止 file / ftp 等；默认超时 3 秒，
 * 避免探测内网不可达地址时把请求线程长时间占住。
 */
public final class UrlProbeUtil {

    private static final int DEFAULT_TIMEOUT_MS = 3000;

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(DEFAULT_TIMEOUT_MS))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private UrlProbeUtil() {
    }

    /**
     * 探测结果。
     *
     * @param reachable 是否可达（拿到任意 HTTP 响应即视为可达）
     * @param status    HTTP 状态码，未拿到响应时为 -1
     * @param costMs    耗时（毫秒）
     * @param targetUrl 实际探测的完整地址
     * @param message   给人看的说明文案
     */
    public record Result(boolean reachable, int status, long costMs, String targetUrl, String message) {
    }

    /**
     * 探测地址连通性。
     *
     * @param url       完整 URL，必须 http/https 开头
     * @param timeoutMs 超时毫秒，{@code <= 0} 取默认 3000
     */
    public static Result probe(String url, int timeoutMs) {
        String target = StrUtil.trim(url);
        if (StrUtil.isBlank(target)) {
            return new Result(false, -1, 0, url, "地址不能为空");
        }
        if (!target.startsWith("http://") && !target.startsWith("https://")) {
            return new Result(false, -1, 0, target, "仅支持 http/https 地址，相对路径请补全为完整地址后测试");
        }
        URI uri;
        try {
            uri = URI.create(target);
        } catch (Exception e) {
            return new Result(false, -1, 0, target, "地址格式不正确：" + e.getMessage());
        }
        long timeout = timeoutMs > 0 ? timeoutMs : DEFAULT_TIMEOUT_MS;

        // 先 HEAD，部分服务端不支持 HEAD 会返回 405/501，再用 GET 复核一次
        Result head = send(uri, "HEAD", timeout);
        if (head.reachable() && head.status() > 0 && head.status() < 400) {
            return head;
        }
        Result get = send(uri, "GET", timeout);
        // 只要 GET 拿到响应，就以 GET 的结果为准（HEAD 被拒不代表地址不可用）
        return get.reachable() ? get : head;
    }

    private static Result send(URI uri, String method, long timeoutMs) {
        long start = System.currentTimeMillis();
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("User-Agent", "yudao-form-connect-test/1.0");
            if ("HEAD".equals(method)) {
                builder.method("HEAD", HttpRequest.BodyPublishers.noBody());
            } else {
                builder.GET();
            }
            HttpResponse<Void> response = CLIENT.send(builder.build(),
                    HttpResponse.BodyHandlers.discarding());
            long cost = System.currentTimeMillis() - start;
            int status = response.statusCode();
            String message = status >= 200 && status < 400
                    ? "连通正常（HTTP " + status + "）"
                    : "地址可访问但返回 HTTP " + status + "，请确认接口是否正常";
            return new Result(true, status, cost, uri.toString(), message);
        } catch (java.net.http.HttpTimeoutException e) {
            return new Result(false, -1, System.currentTimeMillis() - start, uri.toString(),
                    "连接超时（" + timeoutMs + "ms）");
        } catch (Exception e) {
            return new Result(false, -1, System.currentTimeMillis() - start, uri.toString(),
                    "连接失败：" + StrUtil.blankToDefault(e.getMessage(), e.getClass().getSimpleName()));
        }
    }
}
