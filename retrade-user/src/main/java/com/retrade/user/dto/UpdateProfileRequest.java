package com.retrade.user.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * 资料更新请求（PATCH /api/v1/users/me）。
 *
 * <p>三个字段均为可选；传入 null / 空字符串表示不更新该项。</p>
 */
@Schema(description = "资料更新请求（PATCH /api/v1/users/me）")
public class UpdateProfileRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 昵称（≤50） */
    @Schema(description = "昵称（≤50）")
    private String nickname;
    /** 个人简介（≤200） */
    @Schema(description = "个人简介（≤200）")
    private String intro;
    /** 头像 URL（≤255，由 /avatar 上传返回） */
    @Schema(description = "头像 URL（≤255，由 /avatar 上传返回）")
    private String avatar;

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getIntro() {
        return intro;
    }

    public void setIntro(String intro) {
        this.intro = intro;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }
}
