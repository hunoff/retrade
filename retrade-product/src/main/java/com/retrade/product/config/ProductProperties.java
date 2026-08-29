package com.retrade.product.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 商品模块业务开关（绑定 {@code retrade.product.*}）。
 *
 * <p>{@code autoApprove} 对应 BR4：「发布默认进入待审核或已上架（取决于审核策略开关）」。</p>
 */
@ConfigurationProperties(prefix = "retrade.product")
public class ProductProperties {

    /** 发布后是否直接上架：true=跳过审核直接上架；false=进入待审核等管理员审核 */
    private boolean autoApprove = true;
    /** 单商品图片上限（BR4） */
    private int maxImages = 9;
    /** 相关推荐条数（P0 契约 §4.8：≤6） */
    private int relatedLimit = 6;

    public boolean isAutoApprove() {
        return autoApprove;
    }

    public void setAutoApprove(boolean autoApprove) {
        this.autoApprove = autoApprove;
    }

    public int getMaxImages() {
        return maxImages;
    }

    public void setMaxImages(int maxImages) {
        this.maxImages = maxImages;
    }

    public int getRelatedLimit() {
        return relatedLimit;
    }

    public void setRelatedLimit(int relatedLimit) {
        this.relatedLimit = relatedLimit;
    }
}
