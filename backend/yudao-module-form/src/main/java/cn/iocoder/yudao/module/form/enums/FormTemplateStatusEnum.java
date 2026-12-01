package cn.iocoder.yudao.module.form.enums;

import cn.hutool.core.util.ArrayUtil;
import cn.iocoder.yudao.framework.common.core.ArrayValuable;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 表单模板状态枚举
 *
 * @author 芋道源码
 */
@Getter
@AllArgsConstructor
public enum FormTemplateStatusEnum implements ArrayValuable<String> {

    DRAFT("DRAFT", "草稿"),
    PUBLISHED("PUBLISHED", "已上线"),
    OFFLINE("OFFLINE", "已下线");

    public static final String[] ARRAYS = Arrays.stream(values()).map(FormTemplateStatusEnum::getStatus).toArray(String[]::new);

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

    public static boolean isPublished(String status) {
        return PUBLISHED.getStatus().equals(status);
    }

    public static boolean isOffline(String status) {
        return OFFLINE.getStatus().equals(status);
    }

}