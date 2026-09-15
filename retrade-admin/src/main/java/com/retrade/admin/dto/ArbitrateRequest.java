package com.retrade.admin.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * 后台纠纷仲裁请求（M4 步骤6）。
 *
 * <p>{@code decision}：{@code buyer_wins} 判买家胜（退款）/ {@code seller_wins} 判卖家胜（关单不退）。
 * {@code buyerCreditDelta}/{@code sellerCreditDelta}：对买卖双方的信用分调整（正加负扣，0 表示不调整）。</p>
 */
@Schema(description = "后台纠纷仲裁请求（M4 步骤6）")
public class ArbitrateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 仲裁结论：buyer_wins / seller_wins */
    @Schema(description = "仲裁结论：buyer_wins / seller_wins")
    private String decision;

    /** 仲裁理由（留痕进 admin_operation_log，并作为退款账本 remark） */
    @Schema(description = "仲裁理由（留痕进 admin_operation_log，并作为退款账本 remark）")
    private String reason;

    /** 买家信用分变动（默认 0） */
    @Schema(description = "买家信用分变动（默认 0）")
    private int buyerCreditDelta = 0;

    /** 卖家信用分变动（默认 0） */
    @Schema(description = "卖家信用分变动（默认 0）")
    private int sellerCreditDelta = 0;

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public int getBuyerCreditDelta() {
        return buyerCreditDelta;
    }

    public void setBuyerCreditDelta(int buyerCreditDelta) {
        this.buyerCreditDelta = buyerCreditDelta;
    }

    public int getSellerCreditDelta() {
        return sellerCreditDelta;
    }

    public void setSellerCreditDelta(int sellerCreditDelta) {
        this.sellerCreditDelta = sellerCreditDelta;
    }
}
