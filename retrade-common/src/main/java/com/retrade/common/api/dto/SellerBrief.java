package com.retrade.common.api.dto;

import java.io.Serializable;

/**
 * 卖家公开概要（跨模块契约，置于 retrade-common）。
 *
 * <p>搜索 / 订单 / 售后等模块需要补全卖家昵称、头像、信用分时使用，避免各自直访 user 库。
 * 只暴露公开字段，不含手机号邮箱。</p>
 */
public class SellerBrief implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String nickname;
    private String avatar;
    private Integer creditScore;

    public SellerBrief() {
    }

    public SellerBrief(Long id, String nickname, String avatar, Integer creditScore) {
        this.id = id;
        this.nickname = nickname;
        this.avatar = avatar;
        this.creditScore = creditScore;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public Integer getCreditScore() {
        return creditScore;
    }

    public void setCreditScore(Integer creditScore) {
        this.creditScore = creditScore;
    }
}
