package com.retrade.user.dto;

/**
 * 后台封禁/解禁用户请求体（步骤 7）。
 *
 * <p>status：0 禁用（封禁） / 1 正常（解禁）。</p>
 */
public class UserStatusUpdateRequest {

    /** 0 禁用 1 正常 */
    private Integer status;

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
