package com.retrade.product.dto;

import java.io.Serializable;

/**
 * 卖家概要（《P0 接口契约》§2.2 的 seller 对象）。
 *
 * <p>只暴露公开字段：昵称 / 头像 / 信用分，不含手机号邮箱。</p>
 */
public class SellerBriefVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String nickname;
    private String avatar;
    private Integer creditScore;

    public SellerBriefVO() {
    }

    public SellerBriefVO(Long id, String nickname, String avatar, Integer creditScore) {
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
