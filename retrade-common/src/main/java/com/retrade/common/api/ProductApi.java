package com.retrade.common.api;

import java.math.BigDecimal;

/**
 * 商品域对外能力（跨模块调用契约，置于 retrade-common）。
 *
 * <p>交易域（retrade-trade）下单时通过本接口访问商品，<b>不直接持有 product 的 DB mapper</b>，
 * 以符合模块化单体「不跨模块直访对方 DB」的硬约束。实现由 {@code retrade-product} 提供。</p>
 *
 * <p>所有抛错统一用 {@code com.retrade.common.core.exception.BizException(ErrorCode, detail)}，
 * 由 retrade-common 的全局异常处理器映射为统一 {@code Result}。</p>
 */
public interface ProductApi {

    /**
     * 校验商品在售并取下单快照（含当前库存用于 Redis 预占）。
     *
     * @param productId 商品 id
     * @return 在售快照（含 sellerId/title/price/coverImage/stock）
     * @throws com.retrade.common.core.exception.BizException 非在售 → A3004
     */
    ProductOrderSnapshot getOnSaleSnapshot(Long productId);

    /**
     * 取商品概要（不限状态，用于购物车展示）。
     *
     * @return 概要；商品不存在返回 {@code null}
     */
    ProductSummary getSummary(Long productId);

    /**
     * 乐观锁扣减库存。
     *
     * @param productId 商品 id
     * @param quantity  扣减数量（>0）
     * @return 受影响行数；0 表示库存不足或非在售（调用方应回滚并提示）
     */
    int decrementStock(Long productId, int quantity);

    /**
     * 恢复库存（取消 / 超时释放 / 退款时调用）。
     *
     * <p>无乐观锁、纯增量回加（{@code stock = stock + quantity}），供交易域在订单取消、
     * 未支付超时、售后退款时把先前扣减的库存还给商品。配合 {@code StockLockManager.ensureStock}
     * 重新刷新 Redis 镜像，使后续下单预占看到正确库存。</p>
     *
     * @param productId 商品 id
     * @param quantity  恢复数量（>0）
     * @return 受影响行数（恒 ≥0）
     */
    int restoreStock(Long productId, int quantity);

    /** 下单快照：在售校验通过后的商品关键信息 + 当前库存 */
    class ProductOrderSnapshot {
        public Long productId;
        public Long sellerId;
        public String title;
        public BigDecimal price;
        public String coverImage;
        public int stock;

        public ProductOrderSnapshot(Long productId, Long sellerId, String title,
                                     BigDecimal price, String coverImage, int stock) {
            this.productId = productId;
            this.sellerId = sellerId;
            this.title = title;
            this.price = price;
            this.coverImage = coverImage;
            this.stock = stock;
        }

        public Long getProductId() {
            return productId;
        }

        public Long getSellerId() {
            return sellerId;
        }

        public String getTitle() {
            return title;
        }

        public BigDecimal getPrice() {
            return price;
        }

        public String getCoverImage() {
            return coverImage;
        }

        public int getStock() {
            return stock;
        }
    }

    /** 商品概要：购物车展示用，含状态便于前端置灰 */
    class ProductSummary {
        public Long productId;
        public Long sellerId;
        public String title;
        public BigDecimal price;
        public String coverImage;
        public Integer status;
        public int stock;

        public ProductSummary(Long productId, Long sellerId, String title,
                              BigDecimal price, String coverImage, Integer status, int stock) {
            this.productId = productId;
            this.sellerId = sellerId;
            this.title = title;
            this.price = price;
            this.coverImage = coverImage;
            this.status = status;
            this.stock = stock;
        }

        public boolean isOnSale() {
            return status != null && status == 2;
        }
    }
}
