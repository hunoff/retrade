package com.retrade.admin.dto;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 封禁 / 解禁用户请求体。
 */
@Schema(description = "封禁 / 解禁用户请求体")
public class BanUserRequest {

    /** 0 禁用 / 1 正常 */
    @Schema(description = "0 禁用 / 1 正常")
    private Integer status;
    /** 操作原因（可选，落 admin_operation_log） */
    @Schema(description = "操作原因（可选，落 admin_operation_log）")
    private String reason;

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
