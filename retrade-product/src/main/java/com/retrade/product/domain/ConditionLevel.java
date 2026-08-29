package com.retrade.product.domain;

import java.util.Arrays;

/**
 * 商品成色（{@code product.condition_level}）。
 *
 * <p>《P0 接口契约》§1.6：1 全新 / 2 几乎全新 / 3 轻微使用 / 4 明显使用 / 5 报废。</p>
 */
public enum ConditionLevel {

    NEW(1, "全新"),
    LIKE_NEW(2, "几乎全新"),
    LIGHT_USE(3, "轻微使用"),
    OBVIOUS_USE(4, "明显使用"),
    WORN(5, "报废");

    private final int code;
    private final String text;

    ConditionLevel(int code, String text) {
        this.code = code;
        this.text = text;
    }

    public int getCode() {
        return code;
    }

    public String getText() {
        return text;
    }

    public static ConditionLevel fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        return Arrays.stream(values())
                .filter(c -> c.code == code)
                .findFirst()
                .orElse(null);
    }

    /** 是否合法成色值（1–5） */
    public static boolean isValid(Integer code) {
        return fromCode(code) != null;
    }
}
