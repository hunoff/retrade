package com.retrade.product.dto;

/**
 * 管理员审核/封禁商品请求体。
 *
 * <ul>
 *   <li>action：approve 通过 / reject 驳回 / ban 违规封禁 / off_shelf 下架</li>
 *   <li>reason：违规原因，ban 时必填（BR6 留痕）</li>
 * </ul>
 */
public class AdminAuditRequest {

    /** approve / reject / ban / off_shelf */
    private String action;
    /** 违规原因（ban 必填） */
    private String reason;

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
