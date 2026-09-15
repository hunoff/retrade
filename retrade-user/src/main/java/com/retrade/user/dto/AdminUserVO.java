package com.retrade.user.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * 后台用户列表视图（步骤 7）。
 *
 * <p>phone / email 已脱敏；role / status 附带中文文案，便于后台直接展示。</p>
 */
@Schema(description = "后台用户列表视图（步骤 7）")
public class AdminUserVO {

    @Schema(description = "id")
    private Long id;
    @Schema(description = "username")
    private String username;
    @Schema(description = "nickname")
    private String nickname;
    /** 脱敏手机号 */
    @Schema(description = "脱敏手机号")
    private String phone;
    /** 脱敏邮箱 */
    @Schema(description = "脱敏邮箱")
    private String email;
    /** 0 普通用户 1 认证商家 */
    @Schema(description = "0 普通用户 1 认证商家")
    private Integer role;
    @Schema(description = "roleText")
    private String roleText;
    /** 0 禁用 1 正常 */
    @Schema(description = "0 禁用 1 正常")
    private Integer status;
    @Schema(description = "statusText")
    private String statusText;
    @Schema(description = "creditScore")
    private Integer creditScore;
    @Schema(description = "createdAt")
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Integer getRole() {
        return role;
    }

    public void setRole(Integer role) {
        this.role = role;
    }

    public String getRoleText() {
        return roleText;
    }

    public void setRoleText(String roleText) {
        this.roleText = roleText;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getStatusText() {
        return statusText;
    }

    public void setStatusText(String statusText) {
        this.statusText = statusText;
    }

    public Integer getCreditScore() {
        return creditScore;
    }

    public void setCreditScore(Integer creditScore) {
        this.creditScore = creditScore;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
