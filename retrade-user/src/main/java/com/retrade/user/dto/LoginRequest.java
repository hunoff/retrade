package com.retrade.user.dto;

import java.io.Serializable;

/**
 * 登录请求（《P0 接口契约》§3.2）。
 *
 * <p>account 支持用户名 / 手机号 / 邮箱；password 明文。</p>
 */
public class LoginRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户名 / 手机号 / 邮箱 */
    private String account;

    /** 密码明文 */
    private String password;

    public String getAccount() {
        return account;
    }

    public void setAccount(String account) {
        this.account = account;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
