package com.retrade.common.core.domain;

/**
 * 平台会员角色枚举。
 *
 * <p>对应 {@code member.role} 列（int）。设计文档里的 sys_user 管理员在本项目统一落到 member.role=2，
 * admin_operation_log.admin_id 直接引用 member.id，不再单独维护后台管理员表。</p>
 */
public enum MemberRole {

    NORMAL(0, "普通用户"),
    MERCHANT(1, "认证商家"),
    ADMIN(2, "平台管理员");

    private final int code;
    private final String desc;

    MemberRole(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static MemberRole fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (MemberRole role : values()) {
            if (role.code == code) {
                return role;
            }
        }
        return null;
    }
}
