package cn.iocoder.yudao.module.system.enums.dict;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Objects;

/**
 * 字典来源枚举 —— 对应 {@code system_dict_type.source}，用于区分字典数据是谁创建的。
 *
 * <p>「表单设计器 → 场景业务字典」（{@code /form/dict/**}）与「系统管理 → 字典管理」共用
 * {@code system_dict_type} / {@code system_dict_data} 两张表。两者在业务上必须隔离：
 * <ul>
 *   <li>{@link #COMMON}（公共字典）是系统级字典，<b>任何界面/模块都可以查到</b>，设计器也可以引用它；</li>
 *   <li>{@link #FORM_DESIGNER}（表单设计器-数据字典）只属于设计器，<b>系统管理的字典接口
 *       查不到它</b>（分页、导出、下拉选项、字典项列表一律按 source 过滤）。</li>
 * </ul>
 *
 * <p>隔离是单侧的：过滤只在「公共字典」的查询入口做一次（公共接口只查 {@link #COMMON}），
 * 设计器侧不限制 source，因此公共字典在设计器里依然可见可用。
 *
 * @author dynamic-form（对齐 dtps DictSourceEnum）
 */
@Getter
@AllArgsConstructor
public enum DictSourceEnum {

    /** 公共字典：系统管理的「字典管理」维护，所有模块可见可引用。 */
    COMMON("COMMON", "公共字典"),

    /** 表单设计器-数据字典：只在「表单设计器 → 场景业务字典」菜单内可见。 */
    FORM_DESIGNER("FORM_DESIGNER", "表单设计器-数据字典");

    /** 落库值（{@code system_dict_type.source}）。 */
    private final String source;

    /** 中文名称。 */
    private final String name;

    /**
     * 历史数据兜底：{@code source} 列加之前就存在的字典一律视为公共字典。
     * 任何来源为 {@code null} / 空串的数据都当作 {@link #COMMON}，避免公共字典整体消失。
     */
    public static DictSourceEnum of(String source) {
        if (source == null || source.isBlank()) {
            return COMMON;
        }
        String trimmed = source.trim();
        return Arrays.stream(values())
                .filter(e -> Objects.equals(e.source, trimmed))
                .findFirst()
                .orElse(COMMON);
    }

    /** 是否是公共字典（{@code null} / 空串也算）。 */
    public static boolean isCommon(String source) {
        return of(source) == COMMON;
    }

    /** 公共字典的查询过滤条件：{@code (source = 'COMMON' OR source IS NULL)}。 */
    public static String commonFilterSql() {
        return "(source = '" + COMMON.source + "' OR source IS NULL)";
    }
}
