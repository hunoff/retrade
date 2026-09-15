package com.retrade.admin.dto;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 商品审核请求体。
 */
@Schema(description = "商品审核请求体")
public class AuditRequest {

    /** approve 通过 / reject 驳回 / ban 违规封禁 / off_shelf 下架 */
    @Schema(description = "approve 通过 / reject 驳回 / ban 违规封禁 / off_shelf 下架")
    private String action;
    /** 违规原因（ban 必填，BR6 留痕） */
    @Schema(description = "违规原因（ban 必填，BR6 留痕）")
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
