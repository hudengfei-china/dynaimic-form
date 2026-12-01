package cn.iocoder.yudao.module.form.framework.schema;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.form.dal.dataobject.template.FormTemplateDO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 数据写入校验层单测：覆盖 form-create v3 解析、字段白名单、必填、规则、精度。
 */
class FormDataValidatorTest {

    private FormDataValidator validator;

    @BeforeEach
    void setUp() {
        // JsonUtils 在无 Spring 容器时未初始化，这里用反射注入 Jackson3 ObjectMapper
        try {
            java.lang.reflect.Field f = JsonUtils.class.getDeclaredField("objectMapper");
            f.setAccessible(true);
            f.set(null, tools.jackson.databind.json.JsonMapper.builder().build());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        validator = new FormDataValidator();
        FormSchemaConverter converter = new FormSchemaConverter();
        try {
            java.lang.reflect.Field f = FormDataValidator.class.getDeclaredField("schemaConverter");
            f.setAccessible(true);
            f.set(validator, converter);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /** 构造一个含 input(必填+正则)、number(精度)、select(选项) 的模板 */
    private FormTemplateDO template() {
        FormTemplateDO t = new FormTemplateDO();
        t.setConf("{}");
        t.setFields(List.of(
                "{\"type\":\"input\",\"field\":\"name\",\"title\":\"姓名\",\"validate\":[{\"required\":true},{\"pattern\":\"/^[\\\\u4e00-\\\\u9fa5]+$/\",\"message\":\"姓名必须为中文\"}],\"props\":{\"maxlen\":10}}",
                "{\"type\":\"inputNumber\",\"field\":\"score\",\"title\":\"分数\",\"props\":{\"min\":0,\"max\":100,\"precision\":2}}",
                "{\"type\":\"select\",\"field\":\"city\",\"title\":\"城市\",\"options\":[{\"label\":\"北京\",\"value\":\"bj\"}]}",
                "{\"type\":\"divider\",\"field\":\"div1\",\"title\":\"分隔线\"}"
        ));
        return t;
    }

    @Test
    void testNormalize_合法数据按schema顺序输出() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("name", "张三");
        data.put("score", 95.5);
        data.put("city", "bj");
        Map<String, Object> out = validator.normalize(template(), null, data);
        assertEquals(List.of("name", "score", "city"), List.copyOf(out.keySet()));
        assertTrue(out.get("score") instanceof java.math.BigDecimal);
    }

    @Test
    void testNormalize_拒绝非法字段() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("name", "张三");
        data.put("hacker_field", "注入");
        ServiceException ex = assertThrows(ServiceException.class,
                () -> validator.normalize(template(), null, data));
        assertTrue(ex.getMessage().contains("不在当前表单定义中"));
    }

    @Test
    void testNormalize_必填校验() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("score", 80);
        ServiceException ex = assertThrows(ServiceException.class,
                () -> validator.normalize(template(), null, data));
        assertTrue(ex.getMessage().contains("姓名 为必填项"), ex.getMessage());
    }

    @Test
    void testNormalize_正则与自定义提示() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("name", "Tom");
        ServiceException ex = assertThrows(ServiceException.class,
                () -> validator.normalize(template(), null, data));
        assertTrue(ex.getMessage().contains("姓名必须为中文"), ex.getMessage());
    }

    @Test
    void testNormalize_数值范围与精度() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("name", "张三");
        data.put("score", 95.123);
        ServiceException ex = assertThrows(ServiceException.class,
                () -> validator.normalize(template(), null, data));
        assertTrue(ex.getMessage().contains("小数位不能超过"), ex.getMessage());

        data.put("score", 101);
        ex = assertThrows(ServiceException.class, () -> validator.normalize(template(), null, data));
        assertTrue(ex.getMessage().contains("不能大于"), ex.getMessage());
    }

    @Test
    void testNormalize_空值不落键() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("name", "张三");
        data.put("city", "");
        Map<String, Object> out = validator.normalize(template(), null, data);
        assertFalse(out.containsKey("city"));
    }
}
