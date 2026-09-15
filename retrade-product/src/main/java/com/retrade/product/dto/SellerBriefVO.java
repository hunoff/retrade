package com.retrade.product.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * 卖家概要（《P0 接口契约》§2.2 的 seller 对象）。
 *
 * <p>只暴露公开字段：昵称 / 头像 / 信用分，不含手机号邮箱。</p>
 */
@Schema(description = "卖家概要（《P0 接口契约》§2.2 的 seller 对象）")
public class SellerBriefVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "id")
    private Long id;
    @Schema(description = "nickname")
    private String nickname;
    @Schema(description = "avatar")
    private String avatar;
    @Schema(description = "creditScore")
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
