package com.retrade.admin.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * 后台纠纷仲裁结果（M4 步骤6）。
 */
@Schema(description = "后台纠纷仲裁结果（M4 步骤6）")
public class ArbitrateResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "orderId")
    private Long orderId;
    /** 仲裁结论：buyer_wins / seller_wins */
    @Schema(description = "仲裁结论：buyer_wins / seller_wins")
    private String decision;
    /** 是否判买家胜（退款） */
    @Schema(description = "是否判买家胜（退款）")
    private boolean buyerWins;
    /** 实际执行的售后单号 */
    @Schema(description = "实际执行的售后单号")
    private String afterNo;
    /** 是否完成退款（仅 buyer_wins 为 true） */
    @Schema(description = "是否完成退款（仅 buyer_wins 为 true）")
    private boolean refunded;

    public ArbitrateResultVO() {
    }

    public ArbitrateResultVO(Long orderId, String decision, boolean buyerWins, String afterNo, boolean refunded) {
        this.orderId = orderId;
        this.decision = decision;
        this.buyerWins = buyerWins;
        this.afterNo = afterNo;
        this.refunded = refunded;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public boolean isBuyerWins() {
        return buyerWins;
    }

    public void setBuyerWins(boolean buyerWins) {
        this.buyerWins = buyerWins;
    }

    public String getAfterNo() {
        return afterNo;
    }

    public void setAfterNo(String afterNo) {
        this.afterNo = afterNo;
    }

    public boolean isRefunded() {
        return refunded;
    }

    public void setRefunded(boolean refunded) {
        this.refunded = refunded;
    }
}
