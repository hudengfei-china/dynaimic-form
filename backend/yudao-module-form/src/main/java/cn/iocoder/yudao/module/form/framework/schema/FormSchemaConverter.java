package cn.iocoder.yudao.module.form.framework.schema;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 设计器配置（{@code conf} + {@code fields}）→ 结构化字段定义 {@link SchemaField}。
 *
 * <p>移植自 dtps dev 分支的 {@code FormSchemaConverter}，针对本项目只跑 form-create v3
 * （{@code fields} 每一项就是一个完整 rule JSON）的现状做了精简：
 * <ul>
 *   <li>以 {@code fields} 为主路径，逐项解析 rule；</li>
 *   <li>{@code conf} 里若含 {@code rules/rule/list/fields} 数组，也兼容解析（老数据兜底）；</li>
 *   <li>布局容器（row/col/card/tabs…）递归子节点，自身不产字段；</li>
 *   <li>选项类控件取不到选项时降级为 input，避免「保存草稿」整体失败；</li>
 *   <li>使用本项目 Jackson3 的 {@link JsonUtils#parseTree(String)}，不依赖 Jackson2。</li>
 * </ul>
 */
@Slf4j
@Component
public class FormSchemaConverter {

    /** 已登记的内部控件类型（tag 本身即内部类型时直接沿用） */
    private static final Set<String> KNOWN_TYPES = Set.of(
            "input", "textarea", "number", "select", "mselect", "radio", "checkbox", "switch",
            "date", "time", "user", "dept", "upload", "image", "calc", "divider", "desc");

    /** 归一化组件名 → 内部控件类型 */
    private static final Map<String, String> TAG_TYPE_MAP = new LinkedHashMap<>();

    /** 视为布局容器（不产字段，只递归子节点）的组件名 */
    private static final Set<String> LAYOUT_TAGS = Set.of(
            "row", "col", "card", "group", "tabs", "tabpane", "fieldset", "table", "td", "grid", "flex");

    static {
        // Element Plus / form-create 常见写法（键已去 -/_ 并转小写）
        TAG_TYPE_MAP.put("elinput", "input");
        TAG_TYPE_MAP.put("elinputnumber", "number");
        TAG_TYPE_MAP.put("elselect", "select");
        TAG_TYPE_MAP.put("elradio", "radio");
        TAG_TYPE_MAP.put("elradiogroup", "radio");
        TAG_TYPE_MAP.put("elcheckbox", "checkbox");
        TAG_TYPE_MAP.put("elcheckboxgroup", "checkbox");
        TAG_TYPE_MAP.put("elswitch", "switch");
        TAG_TYPE_MAP.put("eldatepicker", "date");
        TAG_TYPE_MAP.put("eltimepicker", "time");
        TAG_TYPE_MAP.put("elupload", "upload");
        TAG_TYPE_MAP.put("textarea", "textarea");
        TAG_TYPE_MAP.put("eltextarea", "textarea");
        TAG_TYPE_MAP.put("inputnumber", "number");
        TAG_TYPE_MAP.put("selectmultiple", "mselect");
        TAG_TYPE_MAP.put("checkbox", "checkbox");
        TAG_TYPE_MAP.put("radio", "radio");
        TAG_TYPE_MAP.put("datepicker", "date");
        TAG_TYPE_MAP.put("timepicker", "time");
        TAG_TYPE_MAP.put("upload", "upload");
        TAG_TYPE_MAP.put("divider", "divider");
        TAG_TYPE_MAP.put("eldivider", "divider");
    }

    /**
     * 解析入口：conf 规则树 + fields 数组合并为字段列表。
     *
     * @param conf   form-create 的表单级配置 JSON 字符串
     * @param fields 表单项数组，每一项是一个 rule 的 JSON 字符串
     */
    public List<SchemaField> toFields(String conf, List<String> fields) {
        Map<String, SchemaField> byKey = new LinkedHashMap<>();
        Set<String> used = new java.util.HashSet<>();

        // ① conf 里的规则树优先（兼容老 form-generator 数据）
        for (JsonNode rule : extractRules(conf)) {
            collect(rule, byKey, used, 0);
        }
        // ② fields 补齐（form-create v3 主路径）
        if (fields != null) {
            for (String raw : fields) {
                if (StrUtil.isBlank(raw)) {
                    continue;
                }
                try {
                    mergeFieldItem(JsonUtils.parseTree(raw), byKey, used);
                } catch (Exception e) {
                    log.warn("[FormSchemaConverter] 字段配置解析失败，已跳过：{}", StrUtil.maxLength(raw, 120), e);
                }
            }
        }
        return new ArrayList<>(byKey.values());
    }

    /** 从 conf 中取出规则数组；取不到返回空（交由 fields 兜底） */
    private List<JsonNode> extractRules(String conf) {
        List<JsonNode> rules = new ArrayList<>();
        if (StrUtil.isBlank(conf)) {
            return rules;
        }
        JsonNode node;
        try {
            node = JsonUtils.parseTree(conf);
        } catch (Exception e) {
            return rules;
        }
        if (node == null || node.isNull()) {
            return rules;
        }
        if (node.isArray()) {
            node.forEach(rules::add);
            return rules;
        }
        if (node.isObject()) {
            for (String key : List.of("rules", "rule", "list", "fields", "items", "children", "formRules")) {
                JsonNode arr = node.get(key);
                if (arr != null && arr.isArray()) {
                    arr.forEach(rules::add);
                    return rules;
                }
            }
        }
        return rules;
    }

    /** 递归收集规则节点（布局容器展开子节点） */
    private void collect(JsonNode node, Map<String, SchemaField> byKey, Set<String> used, int depth) {
        if (node == null || !node.isObject() || depth > 12) {
            return;
        }
        String rawTag = firstTextOrNull(node, "type", "tag");
        String type = mapType(rawTag, node);
        String key = firstTextOrNull(node, "vModel", "field", "__vModel__", "prop", "name");

        if (LAYOUT_TAGS.contains(norm(rawTag)) || (StrUtil.isBlank(key) && hasChildren(node))) {
            // 布局容器 / 无 key 的包装节点：只递归子节点
            for (JsonNode child : children(node)) {
                collect(child, byKey, used, depth + 1);
            }
            return;
        }
        if (StrUtil.isBlank(key)) {
            return;
        }
        SchemaField field = buildField(node, rawTag, type, dedup(key, used));
        byKey.put(field.getKey(), field);
        // 部分控件 key 在子节点上，继续递归以防漏
        for (JsonNode child : children(node)) {
            collect(child, byKey, used, depth + 1);
        }
    }

    /** fields 单项：form-create v3 主路径，完整解析后按 key 合并 */
    private void mergeFieldItem(JsonNode item, Map<String, SchemaField> byKey, Set<String> used) {
        if (item == null || !item.isObject()) {
            return;
        }
        String rawTag = firstTextOrNull(item, "type", "tag");
        String type = mapType(rawTag, item);
        String rawKey = firstTextOrNull(item, "vModel", "field", "__vModel__", "prop", "name");
        if (StrUtil.isBlank(rawKey)) {
            return;
        }
        String key = dedup(StrUtil.trim(rawKey), used);
        SchemaField existing = byKey.get(key);
        SchemaField built = buildField(item, rawTag, type, key);
        if (existing == null) {
            byKey.put(key, built);
        } else {
            // conf 已解析过同名字段时，用 fields 的定义覆盖（fields 是设计器导出的权威数据）
            byKey.put(key, built);
        }
    }

    /** 构造字段（取值一律多键名兜底，兼容两代设计器） */
    private SchemaField buildField(JsonNode node, String rawTag, String type, String key) {
        SchemaField f = new SchemaField();
        f.setKey(key);
        f.setType(type);

        String label = firstTextOrNull(node, "__config__.label", "title", "label", "__config__.title");
        f.setLabel(StrUtil.blankToDefault(StrUtil.trim(label), key));

        JsonNode optionsNode = firstNode(node, "options", "__config__.options");
        String dictCode = firstTextOrNull(node, "dictCode", "__config__.dictCode", "props.dictCode",
                "props.dictType", "dictType", "dsRef", "__config__.dsRef", "props.dsRef",
                "optionsRef", "__config__.optionsRef");
        List<SchemaField.Option> options = readOptions(optionsNode);
        if (Set.of("select", "mselect", "radio", "checkbox").contains(type)) {
            if (options.isEmpty() && StrUtil.isBlank(dictCode)) {
                // 无选项又非字典控件：降级为 input，避免整体校验失败
                log.warn("[FormSchemaConverter] 字段 {} 类型 {} 未取到选项，降级为 input", key, type);
                f.setType("input");
            } else {
                f.setOptions(options);
            }
        } else if (!options.isEmpty()) {
            f.setOptions(options);
        }
        if (StrUtil.isNotBlank(dictCode)) {
            f.setDictCode(StrUtil.trim(dictCode));
        }

        boolean required = Boolean.TRUE.equals(boolOrNull(node, "__config__.required", "required", "rule.required"))
                || hasRequiredValidate(node);
        f.setRequired(required);

        Boolean disabled = boolOrNull(node, "disabled", "__config__.disabled");
        if (disabled != null) {
            f.setDisabled(disabled);
        }
        Boolean inList = boolOrNull(node, "inList", "__config__.inList");
        if (inList != null) {
            f.setInList(inList);
        }
        Boolean readonly = boolOrNull(node, "readonly", "__config__.readonly");
        if (readonly != null) {
            f.setReadonly(readonly);
        }
        // 占位提示 / 默认值：优先取顶层，再取 props / __config__
        String placeholder = firstTextOrNull(node, "placeholder", "props.placeholder", "__config__.placeholder");
        if (StrUtil.isNotBlank(placeholder)) {
            f.setPlaceholder(placeholder);
        }
        JsonNode defaultNode = firstNode(node, "defaultValue", "value", "props.defaultValue");
        if (defaultNode != null && defaultNode.isValueNode()) {
            f.setDefaultValue(defaultNode.isNumber() ? defaultNode.numberValue() : defaultNode.asText());
        }

        Map<String, Object> props = new LinkedHashMap<>();
        // props 里的 maxlen / min / max / precision 是校验关键，逐项读取
        for (String p : List.of("maxlen", "min", "max", "precision")) {
            JsonNode v = firstNode(node, "props." + p, p, "__config__." + p);
            if (v != null && v.isValueNode()) {
                props.put(p, v.isNumber() ? v.numberValue() : v.asText());
            }
        }
        if (!props.isEmpty()) {
            f.setProps(props);
        }

        SchemaField.FieldRules rules = readRules(node, type);
        if (rules != null) {
            f.setRules(rules);
        }
        f.setShowIf(readShowIf(node));
        return f;
    }

    /** 读取 validate 数组里的长度 / 数值 / 正则 / 提示语 */
    private SchemaField.FieldRules readRules(JsonNode node, String type) {
        JsonNode validate = node.get("validate");
        if (validate == null || !validate.isArray() || validate.isEmpty()) {
            return null;
        }
        SchemaField.FieldRules rules = new SchemaField.FieldRules();
        boolean any = false;
        boolean numeric = "number".equals(type);
        for (JsonNode v : validate) {
            if (!v.isObject()) {
                continue;
            }
            String message = firstTextOrNull(v, "message");
            if (v.hasNonNull("min")) {
                if (numeric) {
                    rules.setMinVal(v.get("min").asText());
                } else {
                    rules.setMinLen(v.get("min").asInt());
                }
                any = true;
            }
            if (v.hasNonNull("max")) {
                if (numeric) {
                    rules.setMaxVal(v.get("max").asText());
                } else {
                    rules.setMaxLen(v.get("max").asInt());
                }
                any = true;
            }
            String pattern = firstTextOrNull(v, "pattern");
            if (StrUtil.isNotBlank(pattern)) {
                String regex = StrUtil.trim(pattern);
                if (regex.length() > 1 && regex.startsWith("/") && regex.endsWith("/")) {
                    regex = regex.substring(1, regex.length() - 1);
                }
                rules.setRegex(regex);
                any = true;
            }
            if (StrUtil.isNotBlank(message)) {
                rules.setMessage(StrUtil.trim(message));
                any = true;
            }
            if (v.hasNonNull("unique")) {
                rules.setUnique(v.get("unique").asBoolean());
                any = true;
            }
        }
        return any ? rules : null;
    }

    /** 读取显隐联动配置 */
    private SchemaField.ShowIf readShowIf(JsonNode node) {
        JsonNode showIfNode = firstNode(node, "showIf", "link", "control");
        if (showIfNode == null || !showIfNode.isObject()) {
            return null;
        }
        SchemaField.ShowIf showIf = new SchemaField.ShowIf();
        Boolean enable = boolOrNull(showIfNode, "enable", "enabled");
        showIf.setEnable(enable != null ? enable : Boolean.TRUE);
        String logic = firstTextOrNull(showIfNode, "logic", "connective");
        if (StrUtil.isNotBlank(logic)) {
            showIf.setLogic(logic.toUpperCase());
        }
        JsonNode conds = firstNode(showIfNode, "conds", "conditions", "list");
        if (conds != null && conds.isArray()) {
            List<SchemaField.ShowIf.Cond> list = new ArrayList<>();
            for (JsonNode c : conds) {
                if (!c.isObject()) {
                    continue;
                }
                SchemaField.ShowIf.Cond cond = new SchemaField.ShowIf.Cond();
                cond.setField(firstTextOrNull(c, "field", "key", "name"));
                cond.setOp(firstTextOrNull(c, "op", "operator"));
                JsonNode v = firstNode(c, "value");
                if (v != null && v.isValueNode()) {
                    cond.setValue(v.isNumber() ? v.numberValue() : v.asText());
                }
                list.add(cond);
            }
            showIf.setConds(list);
        }
        return showIf;
    }

    private List<SchemaField.Option> readOptions(JsonNode optionsNode) {
        List<SchemaField.Option> list = new ArrayList<>();
        if (optionsNode == null || !optionsNode.isArray()) {
            return list;
        }
        for (JsonNode o : optionsNode) {
            if (o.isObject()) {
                SchemaField.Option option = new SchemaField.Option();
                option.setLabel(firstTextOrNull(o, "label", "name", "text"));
                option.setValue(firstTextOrNull(o, "value", "val"));
                list.add(option);
            } else if (o.isValueNode()) {
                SchemaField.Option option = new SchemaField.Option();
                String v = o.asText();
                option.setLabel(v);
                option.setValue(v);
                list.add(option);
            }
        }
        return list;
    }

    private boolean hasRequiredValidate(JsonNode node) {
        JsonNode validate = node.get("validate");
        if (validate == null || !validate.isArray()) {
            return false;
        }
        for (JsonNode v : validate) {
            if (v.isObject() && v.hasNonNull("required") && v.get("required").asBoolean()) {
                return true;
            }
        }
        return false;
    }

    /** 归一化组件名（去 -/_ 转小写） */
    private static String norm(String tag) {
        return StrUtil.isBlank(tag) ? "" : tag.replace("-", "").replace("_", "").toLowerCase();
    }

    /** 组件名 → 内部控件类型 */
    private String mapType(String rawTag, JsonNode node) {
        String n = norm(rawTag);
        if (KNOWN_TYPES.contains(n)) {
            return n;
        }
        String mapped = TAG_TYPE_MAP.get(n);
        if (mapped != null) {
            return mapped;
        }
        // 无 tag 时按字段值形态兜底
        if (node.hasNonNull("options") || node.hasNonNull("dictCode")) {
            return "select";
        }
        return "input";
    }

    private boolean hasChildren(JsonNode node) {
        for (JsonNode child : children(node)) {
            if (!child.isValueNode()) {
                return true;
            }
        }
        return false;
    }

    private List<JsonNode> children(JsonNode node) {
        List<JsonNode> out = new ArrayList<>();
        for (String key : List.of("children", "column", "cols", "list", "items", "rule")) {
            JsonNode arr = node.get(key);
            if (arr != null && arr.isArray()) {
                arr.forEach(out::add);
                return out;
            }
        }
        return out;
    }

    /** 字段 key 去重：重名时追加序号后缀，避免后者覆盖前者 */
    private String dedup(String key, Set<String> used) {
        String candidate = StrUtil.trim(key);
        int i = 1;
        while (used.contains(candidate)) {
            candidate = key + "_" + (++i);
        }
        used.add(candidate);
        return candidate;
    }

    private static JsonNode firstNode(JsonNode node, String... paths) {
        for (String path : paths) {
            JsonNode cur = node;
            boolean ok = true;
            for (String part : path.split("\\.")) {
                if (cur == null || !cur.isObject()) {
                    ok = false;
                    break;
                }
                cur = cur.get(part);
            }
            if (ok && cur != null && !cur.isNull()) {
                return cur;
            }
        }
        return null;
    }

    private static String firstTextOrNull(JsonNode node, String... paths) {
        JsonNode n = firstNode(node, paths);
        return n == null ? null : n.asText();
    }

    private static Boolean boolOrNull(JsonNode node, String... paths) {
        JsonNode n = firstNode(node, paths);
        return n == null ? null : n.asBoolean();
    }
}
