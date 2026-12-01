package cn.iocoder.yudao.module.form.framework.util;

import net.sourceforge.pinyin4j.PinyinHelper;

/**
 * 中文名称 → 拼音首字母简称（供「字典编码留空自动生成」使用）。
 *
 * <p>移植自 dtps 的 {@code com.dfcv.cloud.form.common.util.PinyinCodeUtil}，把底层的
 * TinyPinyin 换成 yudao 依赖里已管理的 pinyin4j（{@code com.belerweb:pinyin4j}），
 * 逐字符规则保持一致：
 *
 * <ul>
 *   <li>汉字：取拼音首字母并小写（{@code 用户性别 → yhxb}）；</li>
 *   <li>ASCII 字母 / 数字：原样保留，字母统一小写；</li>
 *   <li>其它（空格、中划线、下划线、标点、括号、emoji）：丢弃。</li>
 * </ul>
 *
 * <p>丢弃分隔符是刻意的：编码只作标识，{@code 场景库-工况 → cjkgk} 比 {@code cjk-gk} 更短，
 * 也避免中划线在 URL / SQL 里被额外转义。
 */
public final class PinyinCodeUtil {

    private PinyinCodeUtil() {
    }

    /**
     * 取字符串的拼音首字母简称。
     *
     * @param text 原始名称，可为 {@code null}
     * @return 小写首字母串；无任何可用字符时返回空串（调用方负责兜底）
     */
    public static String firstLetters(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (isChinese(c)) {
                String initial = firstLetterOf(c);
                if (initial != null) {
                    sb.append(initial);
                }
            } else if (isLowerAsciiLetter(c) || isDigit(c)) {
                sb.append(c);
            } else if (isUpperAsciiLetter(c)) {
                sb.append(Character.toLowerCase(c));
            }
            // 其余字符（空白、中划线、下划线、标点、代理对高位等）一律丢弃
        }
        return sb.toString();
    }

    /** 汉字判定：CJK 统一表意文字基本区 */
    private static boolean isChinese(char c) {
        return c >= 0x4E00 && c <= 0x9FFF;
    }

    /**
     * 单个汉字的拼音首字母（小写）。
     *
     * <p>pinyin4j 对多音字返回多个读音，这里固定取第一个（默认读音），保证结果稳定可预期；
     * 非汉字或转换失败返回 {@code null}。
     */
    private static String firstLetterOf(char c) {
        try {
            String[] pinyins = PinyinHelper.toHanyuPinyinStringArray(c);
            if (pinyins == null || pinyins.length == 0) {
                return null;
            }
            String pinyin = pinyins[0];
            if (pinyin == null || pinyin.isEmpty()) {
                return null;
            }
            char head = Character.toLowerCase(pinyin.charAt(0));
            return isLowerAsciiLetter(head) ? String.valueOf(head) : null;
        } catch (Exception e) {
            // 拼音表缺字等异常不应阻断保存：跳过该字符即可
            return null;
        }
    }

    private static boolean isLowerAsciiLetter(char c) {
        return c >= 'a' && c <= 'z';
    }

    private static boolean isUpperAsciiLetter(char c) {
        return c >= 'A' && c <= 'Z';
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }
}
