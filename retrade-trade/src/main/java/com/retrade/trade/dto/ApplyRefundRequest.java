package com.retrade.trade.dto;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 申请售后（退款）入参（BR2）。
 *
 * <p>对应《P0 接口契约》RefundDTO：{@code type} 1 仅退款 / 2 退货退款；
 * {@code amount} 不传时取订单全额。</p>
 */
@Schema(description = "申请售后（退款）入参（BR2）")
public class ApplyRefundRequest {

    /** 1 仅退款 / 2 退货退款 */
    @Schema(description = "1 仅退款 / 2 退货退款")
    private Integer type;
    /** 退款原因 */
    @Schema(description = "退款原因")
    private String reason;
    /** 退款金额（分/元，可空，空则取订单全额）；须 ≤ 订单金额 */
    @Schema(description = "退款金额（分/元，可空，空则取订单全额）；须 ≤ 订单金额")
    private java.math.BigDecimal amount;

    public Integer getType() {
        return type;
    }

    public void setType(Integer type) {
        this.type = type;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public java.math.BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(java.math.BigDecimal amount) {
        this.amount = amount;
    }
}
