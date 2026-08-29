package com.retrade.product.state;

import java.util.Arrays;

/**
 * 商品状态（对应 {@code product.status}，数据库设计 §5.1）。
 *
 * <p>状态跃迁一律走 {@link ProductStateMachine}，不要直接给 {@code product.status} 赋值。</p>
 */
public enum ProductStatus {

    /** 0 草稿 */
    DRAFT(0, "草稿"),
    /** 1 待审核 */
    PENDING(1, "待审核"),
    /** 2 已上架（买家可见） */
    ON_SALE(2, "已上架"),
    /** 3 已下架 */
    OFF_SHELF(3, "已下架"),
    /** 4 已售罄（终态，BR4：不可删除） */
    SOLD_OUT(4, "已售罄"),
    /** 5 违规封禁 */
    BANNED(5, "违规封禁");

    private final int code;
    private final String desc;

    ProductStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static ProductStatus fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        return Arrays.stream(values())
                .filter(s -> s.code == code)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未知商品状态: " + code));
    }
}
