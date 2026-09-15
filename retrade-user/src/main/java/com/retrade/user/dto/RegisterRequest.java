package com.retrade.user.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * 注册请求（《P0 接口契约》§3.1）。
 *
 * <p>username 为登录名（必填、唯一）；phone/email 至少提供其一（可选，唯一）。
 * 密码明文，后端 BCrypt 加密后落库。</p>
 */
@Schema(description = "注册请求（《P0 接口契约》§3.1）")
public class RegisterRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 登录名（必填，唯一） */
    @Schema(description = "登录名（必填，唯一）")
    private String username;

    /** 手机号（可选，唯一） */
    @Schema(description = "手机号（可选，唯一）")
    private String phone;

    /** 邮箱（可选，唯一） */
    @Schema(description = "邮箱（可选，唯一）")
    private String email;

    /** 密码明文（必填，≥6 位） */
    @Schema(description = "密码明文（必填，≥6 位）")
    private String password;

    /** 昵称（可选，默认取 username） */
    @Schema(description = "昵称（可选，默认取 username）")
    private String nickname;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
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

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }
}
