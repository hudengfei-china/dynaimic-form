package cn.iocoder.yudao.module.form.framework.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link PinyinCodeUtil} 单元测试：验证字典编码自动生成的逐字符规则。
 */
class PinyinCodeUtilTest {

    @Test
    void firstLetters_chinese() {
        assertEquals("yhxb", PinyinCodeUtil.firstLetters("用户性别"));
        assertEquals("cjkgk", PinyinCodeUtil.firstLetters("场景库-工况"));
    }

    @Test
    void firstLetters_mixed() {
        // 字母统一小写，数字保留，分隔符丢弃
        assertEquals("oajblx", PinyinCodeUtil.firstLetters("OA加班类型"));
        assertEquals("cj1", PinyinCodeUtil.firstLetters("场景 1"));
    }

    @Test
    void firstLetters_blank() {
        assertEquals("", PinyinCodeUtil.firstLetters(null));
        assertEquals("", PinyinCodeUtil.firstLetters(""));
        assertEquals("", PinyinCodeUtil.firstLetters("——"));
    }

    @Test
    void firstLetters_asciiOnly() {
        assertEquals("abc123", PinyinCodeUtil.firstLetters("ABC123"));
        assertTrue(PinyinCodeUtil.firstLetters("Status").startsWith("s"));
    }
}
