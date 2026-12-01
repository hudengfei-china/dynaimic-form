package cn.iocoder.yudao.module.form.enums;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 动态表单常量
 */
public final class FormConstants {

    private FormConstants() {
    }

    // ========== 课题类型（form_template.subject_type） ==========

    /** 场景库课题：新增数据前先采集 5 项前置信息 */
    public static final String SUBJECT_TYPE_SCENE = "scene";
    /** 通用课题：无前置信息 */
    public static final String SUBJECT_TYPE_COMMON = "common";
    /** 默认课题类型 */
    public static final String SUBJECT_TYPE_DEFAULT = SUBJECT_TYPE_COMMON;

    /** 合法课题类型集合 */
    public static final Set<String> SUBJECT_TYPES = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(SUBJECT_TYPE_SCENE, SUBJECT_TYPE_COMMON)));

    /** 课题类型非法时的提示文案 */
    public static final String SUBJECT_TYPE_RULE_MESSAGE = "课题类型只能是 scene（场景库课题）或 common（通用）";

    // ========== 场景库课题 · 前置信息（随数据行保存，不占设计器字段） ==========

    /** 前置信息键前缀（设计器字段不会以它开头） */
    public static final String META_KEY_PREFIX = "_meta";
    /** 场景名称 */
    public static final String META_SCENE_NAME = "_metaSceneName";
    /** 场景编码 */
    public static final String META_SCENE_CODE = "_metaSceneCode";
    /** 品系 */
    public static final String META_SERIES = "_metaSeries";
    /** 能源路线 */
    public static final String META_ENERGY_ROUTE = "_metaEnergyRoute";
    /** 细分场景 */
    public static final String META_SUB_SCENE = "_metaSubScene";
    /** 前置信息分组标题 */
    public static final String META_GROUP_LABEL = "场景信息";
    /** 前置信息单项最大长度 */
    public static final int META_FIELD_MAX_LEN = 50;

    /** 场景库课题的 5 个前置字段（有序：决定列表列顺序与前端弹框顺序） */
    public static final Map<String, String> SCENE_META_LABELS;

    static {
        Map<String, String> m = new LinkedHashMap<>();
        m.put(META_SCENE_NAME, "场景名称");
        m.put(META_SCENE_CODE, "场景编码");
        m.put(META_SERIES, "品系");
        m.put(META_ENERGY_ROUTE, "能源路线");
        m.put(META_SUB_SCENE, "细分场景");
        SCENE_META_LABELS = Collections.unmodifiableMap(m);
    }

    // ========== 布局控件类型 ==========

    /** 分割线（不产数据） */
    public static final String WIDGET_DIVIDER = "divider";
    /** 说明文字（不产数据） */
    public static final String WIDGET_DESC = "desc";

    // ========== 数据对比 / 版本对比 ==========

    /** 数据行对比最少行数 */
    public static final int DATA_DIFF_MIN = 2;
    /** 数据行对比最多行数 */
    public static final int DATA_DIFF_MAX = 8;

    /** 差异类型：新增 */
    public static final String DIFF_ADD = "新增";
    /** 差异类型：删除 */
    public static final String DIFF_DEL = "删除";
    /** 差异类型：修改 */
    public static final String DIFF_MOD = "修改";
    /** 差异类型：未变 */
    public static final String DIFF_SAME = "未变";

    /** 模板状态：草稿 */
    public static final String TEMPLATE_STATUS_DRAFT = "DRAFT";
    /** 模板状态：已发布 */
    public static final String TEMPLATE_STATUS_PUBLISHED = "PUBLISHED";

    /** 版本状态：草稿 */
    public static final String VERSION_STATUS_DRAFT = "DRAFT";
    /** 版本状态：审批中 */
    public static final String VERSION_STATUS_APPROVING = "APPROVING";
    /** 版本状态：已发布 */
    public static final String VERSION_STATUS_PUBLISHED = "PUBLISHED";
    /** 版本状态：历史版本 */
    public static final String VERSION_STATUS_HISTORY = "HISTORY";
    /** 版本状态：已驳回 */
    public static final String VERSION_STATUS_REJECTED = "REJECTED";

    /** 首个版本号（对齐 dtps：创建即 V1.0，发布不改号） */
    public static final String DEFAULT_INITIAL_VERSION = "V1.0";

    /** 数据变更类型 */
    public static final String DATA_CHANGE_CREATE = "新增";
    public static final String DATA_CHANGE_UPDATE = "修改";
    public static final String DATA_CHANGE_CHANGE = "变更";

    /** 数据行审批状态 */
    public static final String DATA_APPROVAL_SAVED = "SAVED";
    public static final String DATA_APPROVAL_APPROVING = "APPROVING";
    public static final String DATA_APPROVAL_APPROVED = "APPROVED";
    public static final String DATA_APPROVAL_REJECTED = "REJECTED";

    /** BPM 流程状态，与 yudao BpmProcessInstanceStatusEnum 保持一致 */
    public static final Integer BPM_STATUS_RUNNING = 1;
    public static final Integer BPM_STATUS_APPROVE = 2;
    public static final Integer BPM_STATUS_REJECT = 3;
    public static final Integer BPM_STATUS_CANCEL = 4;

    /** 模板编码前缀，用于 BPM businessKey */
    public static final String BUSINESS_KEY_PREFIX_DATA = "form-data:";
    public static final String BUSINESS_KEY_PREFIX_VERSION = "form-version:";

    /** 表单设计器来源字典在 remark 中的标记 */
    public static final String FORM_DICT_REMARK_PREFIX = "[FORM_DESIGNER]";

    /** 字典来源（system_dict_type.source）：表单设计器-数据字典，只在场景业务字典菜单可见 */
    public static final String DICT_SOURCE_FORM_DESIGNER = "FORM_DESIGNER";
}
