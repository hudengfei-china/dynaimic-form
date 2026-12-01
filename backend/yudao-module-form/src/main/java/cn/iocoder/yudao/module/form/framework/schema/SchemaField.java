package cn.iocoder.yudao.module.form.framework.schema;

import java.util.List;
import java.util.Map;

/**
 * 表单字段的结构化描述（从设计器 conf / fields 解析而来）。
 *
 * <p>移植自 dtps dev 分支的同名类，只保留「数据写入校验」所需的最小字段集，
 * 避免把整个设计器模型搬过来。字段语义与 dtps 保持一致，方便后续继续对齐。
 */
public class SchemaField {

    /** 字段标识（form-create 的 field / vModel） */
    private String key;
    /** 标题（form-create 的 title） */
    private String label;
    /** 归一化控件类型：input / number / select / mselect / radio / checkbox / divider / desc 等 */
    private String type;
    /** 是否必填 */
    private Boolean required;
    /** 是否禁用（禁用的字段不接受提交） */
    private Boolean disabled;
    /** 是否在列表展示（版本对比描述用） */
    private Boolean inList;
    /** 是否只读 */
    private Boolean readonly;
    /** 占位提示（版本对比描述用） */
    private String placeholder;
    /** 默认值（版本对比描述用） */
    private Object defaultValue;
    /** 跨行/跨字段唯一约束（校验规则） */
    private Boolean unique;
    /** 字典编码（选项由运行时字典翻译） */
    private String dictCode;
    /** 内联选项 */
    private List<Option> options;
    /** 控件私有属性：maxlen / min / max / precision 等 */
    private Map<String, Object> props;
    /** 显隐联动条件 */
    private ShowIf showIf;
    /** 校验规则（对应设计器「校验规则」Tab） */
    private FieldRules rules;

    public static class Option {
        private String label;
        private String value;

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }
    }

    /** 校验规则：长度 / 数值范围 / 正则 / 自定义提示 */
    public static class FieldRules {
        private Integer minLen;
        private Integer maxLen;
        private Object minVal;
        private Object maxVal;
        private String regex;
        private String message;
        private Boolean unique;

        public Boolean getUnique() {
            return unique;
        }

        public void setUnique(Boolean unique) {
            this.unique = unique;
        }

        public Integer getMinLen() {
            return minLen;
        }

        public void setMinLen(Integer minLen) {
            this.minLen = minLen;
        }

        public Integer getMaxLen() {
            return maxLen;
        }

        public void setMaxLen(Integer maxLen) {
            this.maxLen = maxLen;
        }

        public Object getMinVal() {
            return minVal;
        }

        public void setMinVal(Object minVal) {
            this.minVal = minVal;
        }

        public Object getMaxVal() {
            return maxVal;
        }

        public void setMaxVal(Object maxVal) {
            this.maxVal = maxVal;
        }

        public String getRegex() {
            return regex;
        }

        public void setRegex(String regex) {
            this.regex = regex;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }

    /** 显隐联动：生效时必填交给前端运行时判定，后端只校验已提交的值 */
    public static class ShowIf {
        private Boolean enable;
        /** 多条件连接方式：AND / OR（版本对比描述用，默认 AND） */
        private String logic;
        private List<Cond> conds;

        public boolean active() {
            return Boolean.TRUE.equals(enable) && conds != null && !conds.isEmpty();
        }

        public String getLogic() {
            return logic;
        }

        public void setLogic(String logic) {
            this.logic = logic;
        }

        public Boolean getEnable() {
            return enable;
        }

        public void setEnable(Boolean enable) {
            this.enable = enable;
        }

        public List<Cond> getConds() {
            return conds;
        }

        public void setConds(List<Cond> conds) {
            this.conds = conds;
        }

        public static class Cond {
            private String field;
            private String op;
            private Object value;

            public String getField() {
                return field;
            }

            public void setField(String field) {
                this.field = field;
            }

            public String getOp() {
                return op;
            }

            public void setOp(String op) {
                this.op = op;
            }

            public Object getValue() {
                return value;
            }

            public void setValue(Object value) {
                this.value = value;
            }
        }
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Boolean getRequired() {
        return required;
    }

    public void setRequired(Boolean required) {
        this.required = required;
    }

    public Boolean getDisabled() {
        return disabled;
    }

    public void setDisabled(Boolean disabled) {
        this.disabled = disabled;
    }

    public Boolean getInList() {
        return inList;
    }

    public void setInList(Boolean inList) {
        this.inList = inList;
    }

    public Boolean getReadonly() {
        return readonly;
    }

    public void setReadonly(Boolean readonly) {
        this.readonly = readonly;
    }

    public String getPlaceholder() {
        return placeholder;
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
    }

    public Object getDefaultValue() {
        return defaultValue;
    }

    public void setDefaultValue(Object defaultValue) {
        this.defaultValue = defaultValue;
    }

    public String getDictCode() {
        return dictCode;
    }

    public void setDictCode(String dictCode) {
        this.dictCode = dictCode;
    }

    public List<Option> getOptions() {
        return options;
    }

    public void setOptions(List<Option> options) {
        this.options = options;
    }

    public Map<String, Object> getProps() {
        return props;
    }

    public void setProps(Map<String, Object> props) {
        this.props = props;
    }

    public ShowIf getShowIf() {
        return showIf;
    }

    public void setShowIf(ShowIf showIf) {
        this.showIf = showIf;
    }

    public FieldRules getRules() {
        return rules;
    }

    public void setRules(FieldRules rules) {
        this.rules = rules;
    }
}
