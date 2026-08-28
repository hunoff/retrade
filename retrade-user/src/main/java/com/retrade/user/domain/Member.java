package com.retrade.user.domain;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 平台用户主表（C2C 买家/卖家）。
 *
 * <p>对应数据库 {@code member} 表（M0 Flyway V1.00__init_retrade_schema.sql）。
 * 设计文档中的 sys_user 在编码时统一对应本表 member；RuoYi 的 sys_user 仅用于后台管理员，
 * 二者通过字段注释与 admin_id 外键区分。</p>
 */
public class Member implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;
    /** 登录名（唯一） */
    private String username;
    /** 手机号（唯一） */
    private String phone;
    /** 邮箱（唯一） */
    private String email;
    /** BCrypt 加密密文 */
    private String password;
    /** 昵称 */
    private String nickname;
    /** 头像 URL（MinIO/CDN） */
    private String avatar;
    /** 个人简介 */
    private String intro;
    /** 信用分，初始 100，违规扣减（BR5） */
    private Integer creditScore;
    /** 0 普通用户 1 认证商家 */
    private Integer role;
    /** 0 禁用 1 正常 */
    private Integer status;
    /** 最近登录时间 */
    private LocalDateTime lastLoginAt;
    /** 逻辑删除标记 0 未删 1 已删 */
    private Integer deleted;
    /** 创建时间 */
    private LocalDateTime createdAt;
    /** 更新时间 */
    private LocalDateTime updatedAt;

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

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getIntro() {
        return intro;
    }

    public void setIntro(String intro) {
        this.intro = intro;
    }

    public Integer getCreditScore() {
        return creditScore;
    }

    public void setCreditScore(Integer creditScore) {
        this.creditScore = creditScore;
    }

    public Integer getRole() {
        return role;
    }

    public void setRole(Integer role) {
        this.role = role;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getLastLoginAt() {
        return lastLoginAt;
    }

    public void setLastLoginAt(LocalDateTime lastLoginAt) {
        this.lastLoginAt = lastLoginAt;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
