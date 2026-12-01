package cn.iocoder.yudao.module.form.framework.schema;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.form.dal.dataobject.template.FormTemplateDO;
import cn.iocoder.yudao.module.form.dal.dataobject.version.FormTemplateVersionDO;
import cn.iocoder.yudao.module.form.enums.FormConstants;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 表单数据写入校验器（移植自 dtps dev 分支的 {@code normalizeData}）。
 *
 * <p>职责：在数据落库前，按模板当前已发布版本的 schema 做三层校验：
 * <ol>
 *   <li><b>字段白名单</b>——只接受设计器定义中的字段，拒绝已删除/伪造的 key；</li>
 *   <li><b>必填与空值</b>——必填字段后端兜底校验（带显隐联动的交给前端运行时）；空值不落键；</li>
 *   <li><b>规则校验</b>——长度、数值范围、正则、number 精度，优先使用设计器填的自定义提示语。</li>
 * </ol>
 *
 * <p>输出是按 schema 字段顺序排列的新 Map，调用方应该用返回值替换入参再落库，
 * 这样 data_json 的键顺序与设计器一致，也自然过滤掉非法字段。
 */
@Component
public class FormDataValidator {

    /** 数据校验失败的错误码（与表单模块错误码段一致） */
    private static final int FORM_DATA_VALIDATE_ERROR_CODE = 1_030_003_100;

    @Resource
    private FormSchemaConverter schemaConverter;

    /**
     * 校验并归一化数据。
     *
     * @param template 表单模板（取其 conf / fields 作为字段定义来源）
     * @param version  已发布版本（优先使用版本冻结的 schema，保证历史版本数据行按当时的定义校验）
     * @param data     待写入数据
     * @return 校验通过、按 schema 顺序排列的数据
     */
    public Map<String, Object> normalize(FormTemplateDO template, FormTemplateVersionDO version,
                                         Map<String, Object> data) {
        return normalize(template, version, data, null, false);
    }

    /**
     * 校验并归一化数据（带场景库前置信息支持）。
     *
     * <p>与 dtps 的 {@code normalizeData} 对齐：场景库课题额外接受 5 个 {@code _meta*} 固定键，
     * 新增时必填、编辑时缺失则沿用该行已存的值（避免「保存即生效」整体替换把前置信息抹掉）。
     *
     * @param existing    该行已存数据（编辑/变更时传入，用于沿用前置信息），新增传 null
     * @param requireMeta 是否强制校验前置信息必填（新增传 true，编辑传 false）
     */
    public Map<String, Object> normalize(FormTemplateDO template, FormTemplateVersionDO version,
                                         Map<String, Object> data, Map<String, Object> existing,
                                         boolean requireMeta) {
        if (data == null) {
            throw error("表单数据不能为空");
        }
        List<SchemaField> fields = resolveFields(template, version);
        // ① 允许提交的字段：非布局、未禁用
        Map<String, SchemaField> allowed = new LinkedHashMap<>();
        for (SchemaField f : fields) {
            if (f == null || StrUtil.isBlank(f.getKey())) {
                continue;
            }
            if ("divider".equals(f.getType()) || "desc".equals(f.getType())) {
                continue;
            }
            if (Boolean.TRUE.equals(f.getDisabled())) {
                continue;
            }
            allowed.put(f.getKey(), f);
        }

        // 场景库课题的前置信息：不占设计器字段，单独一组固定键
        List<SchemaField> metaFields = metaFieldsOf(template.getSubjectType());
        Set<String> metaKeys = new java.util.LinkedHashSet<>();
        for (SchemaField f : metaFields) {
            metaKeys.add(f.getKey());
        }

        // ② key 白名单：拒绝任何不在「设计器定义 + 前置信息」中的字段
        for (String rawKey : data.keySet()) {
            String key = StrUtil.trimToNull(rawKey);
            if (key == null) {
                throw error("表单数据存在空字段名");
            }
            if (!allowed.containsKey(key) && !metaKeys.contains(key)) {
                throw error("字段「" + key + "」不在当前表单定义中（可能已被删除），请刷新页面后重试");
            }
        }

        Map<String, Object> normalized = new LinkedHashMap<>();
        // ③ 前置信息先落键，保持「场景信息」排在 data_json 最前面的视觉顺序
        for (SchemaField f : metaFields) {
            Object raw = data.get(f.getKey());
            if (isEmptyValue(raw) && existing != null) {
                raw = existing.get(f.getKey());
            }
            String value = raw == null ? null : StrUtil.trim(String.valueOf(raw));
            if (StrUtil.isBlank(value)) {
                if (requireMeta) {
                    throw error(StrUtil.blankToDefault(f.getLabel(), f.getKey()) + " 为必填项");
                }
                continue;
            }
            if (value.length() > FormConstants.META_FIELD_MAX_LEN) {
                throw error(StrUtil.blankToDefault(f.getLabel(), f.getKey())
                        + " 长度不能超过 " + FormConstants.META_FIELD_MAX_LEN + " 个字符");
            }
            normalized.put(f.getKey(), value);
        }

        if (allowed.isEmpty()) {
            // 空表单：不阻断保存草稿场景，直接返回已校验的前置信息
            return normalized;
        }

        // ④ 按 schema 顺序逐字段校验
        for (SchemaField f : allowed.values()) {
            Object value = data.get(f.getKey());
            String label = StrUtil.blankToDefault(StrUtil.trim(f.getLabel()), f.getKey());
            boolean hasShowIf = f.getShowIf() != null && f.getShowIf().active();

            if (isEmptyValue(value)) {
                if (Boolean.TRUE.equals(f.getRequired()) && !hasShowIf) {
                    throw error(label + " 为必填项");
                }
                continue; // 空值不落键
            }

            // number 统一收敛为 BigDecimal，否则 precision 校验拿不到准确标度
            if ("number".equals(f.getType()) && !(value instanceof BigDecimal)) {
                try {
                    value = new BigDecimal(String.valueOf(value));
                } catch (NumberFormatException e) {
                    throw error(label + " 必须是数字，当前值：" + value);
                }
            }

            applyRules(label, value, f.getRules());
            applyProps(label, value, f);
            normalized.put(f.getKey(), value);
        }
        return normalized;
    }

    /**
     * 本课题类型对应的前置字段定义（场景库课题 5 项，通用返回空）。
     *
     * <p>返回 {@link SchemaField}，与列表列 / 表单字段同构，前端可直接拼到 columns 前面渲染。
     */
    public List<SchemaField> metaFieldsOf(String subjectType) {
        if (!FormConstants.SUBJECT_TYPE_SCENE.equals(subjectType)) {
            return java.util.Collections.emptyList();
        }
        List<SchemaField> list = new java.util.ArrayList<>(FormConstants.SCENE_META_LABELS.size());
        FormConstants.SCENE_META_LABELS.forEach((key, label) -> {
            SchemaField f = new SchemaField();
            f.setKey(key);
            f.setLabel(label);
            f.setType("input");
            f.setRequired(true);
            f.setInList(true);
            Map<String, Object> props = new LinkedHashMap<>();
            props.put("maxlen", FormConstants.META_FIELD_MAX_LEN);
            props.put("group", FormConstants.META_GROUP_LABEL);
            f.setProps(props);
            list.add(f);
        });
        return list;
    }

    /** 取字段定义：优先用版本冻结的 schema，退回模板当前 conf/fields */
    private List<SchemaField> resolveFields(FormTemplateDO template, FormTemplateVersionDO version) {
        if (version != null && !StrUtil.isBlank(version.getConf())) {
            return schemaConverter.toFields(version.getConf(), version.getFields());
        }
        return schemaConverter.toFields(template.getConf(), template.getFields());
    }

    /** 校验规则 Tab：minLen / maxLen / minVal / maxVal / regex */
    private void applyRules(String label, Object value, SchemaField.FieldRules rules) {
        if (rules == null) {
            return;
        }
        String custom = StrUtil.trimToNull(rules.getMessage());
        String text = String.valueOf(value);

        if (rules.getMinLen() != null && rules.getMinLen() > 0 && text.length() < rules.getMinLen()) {
            throw error(ruleMessage(custom, label + " 长度不能少于 " + rules.getMinLen() + " 个字符"));
        }
        if (rules.getMaxLen() != null && rules.getMaxLen() > 0 && text.length() > rules.getMaxLen()) {
            throw error(ruleMessage(custom, label + " 长度不能超过 " + rules.getMaxLen() + " 个字符"));
        }
        if (isSet(rules.getMinVal()) && toNumber(value, label).compareTo(toNumber(rules.getMinVal(), label)) < 0) {
            throw error(ruleMessage(custom, label + " 不能小于 " + rules.getMinVal()));
        }
        if (isSet(rules.getMaxVal()) && toNumber(value, label).compareTo(toNumber(rules.getMaxVal(), label)) > 0) {
            throw error(ruleMessage(custom, label + " 不能大于 " + rules.getMaxVal()));
        }
        String regex = StrUtil.trimToNull(rules.getRegex());
        if (regex != null) {
            try {
                if (!Pattern.compile(regex).matcher(text).matches()) {
                    throw error(ruleMessage(custom, label + " 格式不正确"));
                }
            } catch (ServiceException e) {
                throw e;
            } catch (Exception e) {
                throw error("字段「" + label + "」的正则规则不合法：" + regex);
            }
        }
    }

    /** 字段属性 Tab：input.maxlen / number.min / max / precision */
    private void applyProps(String label, Object value, SchemaField f) {
        Map<String, Object> props = f.getProps();
        if (props == null || props.isEmpty()) {
            return;
        }
        Object rawMaxlen = props.get("maxlen");
        if (isSet(rawMaxlen)) {
            int max = toInt(rawMaxlen);
            if (max > 0 && String.valueOf(value).length() > max) {
                throw error(label + " 长度不能超过 " + max + " 个字符");
            }
        }
        if (!"number".equals(f.getType())) {
            return;
        }
        Object min = props.get("min");
        if (isSet(min) && toNumber(value, label).compareTo(toNumber(min, label)) < 0) {
            throw error(label + " 不能小于 " + min);
        }
        Object max = props.get("max");
        if (isSet(max) && toNumber(value, label).compareTo(toNumber(max, label)) > 0) {
            throw error(label + " 不能大于 " + max);
        }
        Object precision = props.get("precision");
        if (isSet(precision) && value instanceof BigDecimal) {
            int allowed = toInt(precision);
            int scale = Math.max(0, ((BigDecimal) value).stripTrailingZeros().scale());
            if (scale > allowed) {
                throw error(label + " 小数位不能超过 " + allowed + " 位");
            }
        }
    }

    private static boolean isSet(Object value) {
        return value != null && StrUtil.isNotBlank(String.valueOf(value));
    }

    private static String ruleMessage(String custom, String fallback) {
        return StrUtil.isNotBlank(custom) ? custom : fallback;
    }

    private int toInt(Object value) {
        try {
            return new BigDecimal(String.valueOf(value)).intValueExact();
        } catch (Exception e) {
            throw error("字段配置不合法：" + value);
        }
    }

    private BigDecimal toNumber(Object value, String name) {
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (Exception e) {
            throw error(name + " 的值不是数字：" + value);
        }
    }

    /** 空值判定：null / 空白串 / 空集合 / 空 Map */
    private static boolean isEmptyValue(Object value) {
        if (value == null) {
            return true;
        }
        if (value instanceof String) {
            return StrUtil.isBlank((String) value);
        }
        if (value instanceof Collection) {
            return ((Collection<?>) value).isEmpty();
        }
        if (value instanceof Map) {
            return ((Map<?, ?>) value).isEmpty();
        }
        return false;
    }

    private static ServiceException error(String message) {
        return new ServiceException(FORM_DATA_VALIDATE_ERROR_CODE, message);
    }
}
