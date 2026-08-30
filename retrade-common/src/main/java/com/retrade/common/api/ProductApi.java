package com.retrade.common.api;

import com.retrade.common.api.dto.AuditResultVO;
import com.retrade.common.api.dto.SearchParam;
import com.retrade.common.api.dto.SellerBrief;
import com.retrade.common.core.domain.PageVO;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

    /**
     * 搜索商品（M3 步骤3）。
     *
     * <p>只返回在售（status=2）商品，支持关键词模糊匹配、类目/成色/价格/卖家多维筛选与排序
     * （newest / price_asc / price_desc / credit）。信用排序用冗余列 {@code seller_credit_snapshot}
     * 避免 JOIN 用户表。</p>
     *
     * @param param 搜索参数（page/size 控制分页）
     * @return 分页商品搜索项（含高亮所需的 title/description 原文，由搜索模块在展示层包裹）
     */
    PageVO<ProductSearchItem> searchProducts(SearchParam param);

    /**
     * 取某用户收藏的商品 id 集合（搜索结果标记「已收藏」用）。
     *
     * @param userId 当前用户 member.id
     * @return 收藏的商品 id 集合（空集合而非 null）
     */
    Set<Long> getFavoriteProductIds(Long userId);

    /**
     * 批量取类目名称（搜索结果补类目名用，前端亦可自行从类目树解析）。
     *
     * @param categoryIds 类目 id 集合
     * @return 类目 id → 名称（不存在的 id 不出现在 map 中）
     */
    Map<Long, String> getCategoryBriefs(Set<Long> categoryIds);

    /**
     * 批量取商品所属类目 id（规则版推荐：由收藏/浏览推导偏好类目用）。
     *
     * @param productIds 商品 id 集合
     * @return 商品 id → 类目 id（不存在的 id 不出现在 map 中）
     */
    Map<Long, Long> getProductCategoryIds(Set<Long> productIds);

    /**
     * 管理员审核/封禁商品（BR6）：经状态机校验合法跃迁后变更状态，并写 {@code product_audit_log}。
     *
     * @param adminId  操作者 member.id（M4 平台管理员 role=2）
     * @param productId 商品 id
     * @param action   approve / reject / ban / off_shelf
     * @param reason   违规原因（ban 必填，由实现方校验）
     * @return 审核结果（含新状态与卖家 id，供调用方写 admin_operation_log 与通知）
     * @throws com.retrade.common.core.exception.BizException 商品不存在 → A2001；非法跃迁 → A0006
     */
    AuditResultVO audit(Long adminId, Long productId, String action, String reason);

    /**
     * 管理员新建类目（M4 步骤7 类目配置）。
     *
     * @param name     类目名称（非空）
     * @param parentId 父级 id；一级类目传 0
     * @param level    1 一级 / 2 二级
     * @param sort     排序权重（可空，默认 0）
     * @return 新类目 id
     * @throws com.retrade.common.core.exception.BizException 参数非法 / 父级不存在（A2005）
     */
    long createCategory(String name, Long parentId, Integer level, Integer sort);

    /**
     * 管理员更新类目（M4 步骤7 类目配置）：仅改名称与排序。
     *
     * @throws com.retrade.common.core.exception.BizException 类目不存在 → A2005
     */
    void updateCategory(Long id, String name, Integer sort);

    /**
     * 管理员逻辑删除类目（M4 步骤7 类目配置）。一级类目若仍有子项则拒绝。
     *
     * @throws com.retrade.common.core.exception.BizException 类目不存在 → A2005；含子项 → A0006
     */
    void deleteCategory(Long id);


    /** 搜索商品项：Product 投影，供搜索模块做高亮与卖家补全 */
    class ProductSearchItem {
        public Long id;
        public Long sellerId;
        public Long categoryId;
        public String title;
        public String description;
        public BigDecimal price;
        public BigDecimal originalPrice;
        public String coverImage;
        public Integer conditionLevel;
        public Integer sellerCreditSnapshot;
        public Integer viewCount;
        public Integer favCount;
        public java.time.LocalDateTime createdAt;

        public ProductSearchItem(Long id, Long sellerId, Long categoryId, String title,
                                  String description, BigDecimal price, BigDecimal originalPrice,
                                  String coverImage, Integer conditionLevel, Integer sellerCreditSnapshot,
                                  Integer viewCount, Integer favCount, java.time.LocalDateTime createdAt) {
            this.id = id;
            this.sellerId = sellerId;
            this.categoryId = categoryId;
            this.title = title;
            this.description = description;
            this.price = price;
            this.originalPrice = originalPrice;
            this.coverImage = coverImage;
            this.conditionLevel = conditionLevel;
            this.sellerCreditSnapshot = sellerCreditSnapshot;
            this.viewCount = viewCount;
            this.favCount = favCount;
            this.createdAt = createdAt;
        }

        public Long getId() {
            return id;
        }

        public Long getSellerId() {
            return sellerId;
        }

        public Long getCategoryId() {
            return categoryId;
        }

        public String getTitle() {
            return title;
        }

        public String getDescription() {
            return description;
        }

        public BigDecimal getPrice() {
            return price;
        }

        public BigDecimal getOriginalPrice() {
            return originalPrice;
        }

        public String getCoverImage() {
            return coverImage;
        }

        public Integer getConditionLevel() {
            return conditionLevel;
        }

        public Integer getSellerCreditSnapshot() {
            return sellerCreditSnapshot;
        }

        public Integer getViewCount() {
            return viewCount;
        }

        public Integer getFavCount() {
            return favCount;
        }

        public java.time.LocalDateTime getCreatedAt() {
            return createdAt;
        }
    }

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
