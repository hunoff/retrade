package com.retrade.common.api.dto;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 管理员审核结果视图（跨模块读取用，置于 retrade-common）。
 *
 * <p>由 {@code retrade-product} 的 {@code ProductApi.audit} 返回，承载审核后的新状态与卖家 id，
 * 供 {@code retrade-admin} 写 {@code admin_operation_log} 并发布 {@code ProductAuditEvent} 通知卖家。</p>
 */
@Schema(description = "管理员审核结果视图（跨模块读取用，置于 retrade-common）")
public class AuditResultVO {

    /** 商品 id */
    @Schema(description = "商品 id")
    private Long productId;
    /** 卖家 member.id（发布审核结果通知用） */
    @Schema(description = "卖家 member.id（发布审核结果通知用）")
    private Long sellerId;
    /** 实际执行的动作 approve/reject/ban/off_shelf */
    @Schema(description = "实际执行的动作 approve/reject/ban/off_shelf")
    private String action;
    /** 审核后商品状态（0草稿 1待审核 2已上架 3已下架 4已售罄 5违规封禁） */
    @Schema(description = "审核后商品状态（0草稿 1待审核 2已上架 3已下架 4已售罄 5违规封禁）")
    private Integer newStatus;

    public AuditResultVO() {
    }

    public AuditResultVO(Long productId, Long sellerId, String action, Integer newStatus) {
        this.productId = productId;
        this.sellerId = sellerId;
        this.action = action;
        this.newStatus = newStatus;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public void setSellerId(Long sellerId) {
        this.sellerId = sellerId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public Integer getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(Integer newStatus) {
        this.newStatus = newStatus;
    }
}
