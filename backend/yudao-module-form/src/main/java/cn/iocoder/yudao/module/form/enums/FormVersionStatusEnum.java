package cn.iocoder.yudao.module.form.enums;

import cn.hutool.core.util.ArrayUtil;
import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 表单版本状态枚举
 *
 * @author 芋道源码
 */
@Getter
@AllArgsConstructor
public enum FormVersionStatusEnum implements ArrayValuable<String> {

    DRAFT("DRAFT", "草稿"),
    APPROVING("APPROVING", "审批中"),
    PUBLISHED("PUBLISHED", "已发布"),
    HISTORY("HISTORY", "历史版本"),
    REJECTED("REJECTED", "已驳回");

    public static final String[] ARRAYS = Arrays.stream(values()).map(FormVersionStatusEnum::getStatus).toArray(String[]::new);

    /**
     * 状态
     */
    private final String status;
    /**
     * 状态名
     */
    private final String name;

    @Override
    public String[] array() {
        return ARRAYS;
    }

    public static boolean isDraft(String status) {
        return DRAFT.getStatus().equals(status);
    }

    public static boolean isApproving(String status) {
        return APPROVING.getStatus().equals(status);
    }

    public static boolean isPublished(String status) {
        return PUBLISHED.getStatus().equals(status);
    }

    public static boolean isHistory(String status) {
        return HISTORY.getStatus().equals(status);
    }

    public static boolean isRejected(String status) {
        return REJECTED.getStatus().equals(status);
    }

    public static boolean isEndStatus(String status) {
        return PUBLISHED.getStatus().equals(status) ||
                HISTORY.getStatus().equals(status) ||
                REJECTED.getStatus().equals(status);
    }

}