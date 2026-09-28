package com.retrade.product.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 商品读链路缓存开关（绑定 {@code retrade.cache.product.*}）。
 *
 * <p>cache-aside 策略：商品详情/列表/相关推荐走 Redis。详情加 wait-based singleflight 防击穿、
 * 空标记防穿透、TTL 随机抖动防雪崩；列表用「目录版本号」整体失效（写路径 bump 版本即令旧列表键失效）。
 * 任一 Redis 异常自动降级为直接查库，缓存不致命。</p>
 *
 * <p>test profile 下由 {@code NoopProductReadCache} 直通（不依赖 Redis，IT 确定性强），
 * 故无需在 application-test.yml 单独关闭。</p>
 */
@ConfigurationProperties(prefix = "retrade.cache.product")
public class ProductCacheProperties {

    /** 详情缓存开关 */
    private boolean detailEnabled = true;
    /** 详情 TTL（秒） */
    private int detailTtlSeconds = 300;
    /** 详情 TTL 抖动（秒），用于防雪崩 */
    private int detailJitterSeconds = 60;
    /** 不存在/不可见商品的空标记 TTL（秒），用于防穿透 */
    private int nullTtlSeconds = 60;
    /** 防击穿分布式锁租期（秒） */
    private int lockLeaseSeconds = 5;

    /** 列表缓存开关 */
    private boolean listEnabled = true;
    /** 列表 TTL（秒） */
    private int listTtlSeconds = 60;
    /** 列表 TTL 抖动（秒） */
    private int listJitterSeconds = 15;

    /** 相关推荐缓存开关 */
    private boolean relatedEnabled = true;
    /** 相关推荐 TTL（秒） */
    private int relatedTtlSeconds = 300;
    /** 相关推荐 TTL 抖动（秒） */
    private int relatedJitterSeconds = 60;

    public boolean isDetailEnabled() {
        return detailEnabled;
    }

    public void setDetailEnabled(boolean detailEnabled) {
        this.detailEnabled = detailEnabled;
    }

    public int getDetailTtlSeconds() {
        return detailTtlSeconds;
    }

    public void setDetailTtlSeconds(int detailTtlSeconds) {
        this.detailTtlSeconds = detailTtlSeconds;
    }

    public int getDetailJitterSeconds() {
        return detailJitterSeconds;
    }

    public void setDetailJitterSeconds(int detailJitterSeconds) {
        this.detailJitterSeconds = detailJitterSeconds;
    }

    public int getNullTtlSeconds() {
        return nullTtlSeconds;
    }

    public void setNullTtlSeconds(int nullTtlSeconds) {
        this.nullTtlSeconds = nullTtlSeconds;
    }

    public int getLockLeaseSeconds() {
        return lockLeaseSeconds;
    }

    public void setLockLeaseSeconds(int lockLeaseSeconds) {
        this.lockLeaseSeconds = lockLeaseSeconds;
    }

    public boolean isListEnabled() {
        return listEnabled;
    }

    public void setListEnabled(boolean listEnabled) {
        this.listEnabled = listEnabled;
    }

    public int getListTtlSeconds() {
        return listTtlSeconds;
    }

    public void setListTtlSeconds(int listTtlSeconds) {
        this.listTtlSeconds = listTtlSeconds;
    }

    public int getListJitterSeconds() {
        return listJitterSeconds;
    }

    public void setListJitterSeconds(int listJitterSeconds) {
        this.listJitterSeconds = listJitterSeconds;
    }

    public boolean isRelatedEnabled() {
        return relatedEnabled;
    }

    public void setRelatedEnabled(boolean relatedEnabled) {
        this.relatedEnabled = relatedEnabled;
    }

    public int getRelatedTtlSeconds() {
        return relatedTtlSeconds;
    }

    public void setRelatedTtlSeconds(int relatedTtlSeconds) {
        this.relatedTtlSeconds = relatedTtlSeconds;
    }

    public int getRelatedJitterSeconds() {
        return relatedJitterSeconds;
    }

    public void setRelatedJitterSeconds(int relatedJitterSeconds) {
        this.relatedJitterSeconds = relatedJitterSeconds;
    }
}
