package com.retrade.common.api.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * 后台操作留痕视图（BR6 审计）。admin_operation_log 跨模块读取用。
 */
@Schema(description = "后台操作留痕视图（BR6 审计）")
public class AdminOpLogVO {

    @Schema(description = "id")
    private Long id;
    @Schema(description = "adminId")
    private Long adminId;
    @Schema(description = "adminName")
    private String adminName;
    @Schema(description = "action")
    private String action;
    @Schema(description = "targetType")
    private String targetType;
    @Schema(description = "targetId")
    private Long targetId;
    @Schema(description = "detail")
    private String detail;
    @Schema(description = "createdAt")
    private LocalDateTime createdAt;

    public AdminOpLogVO() {
    }

    public AdminOpLogVO(Long id, Long adminId, String adminName, String action, String targetType,
                        Long targetId, String detail, LocalDateTime createdAt) {
        this.id = id;
        this.adminId = adminId;
        this.adminName = adminName;
        this.action = action;
        this.targetType = targetType;
        this.targetId = targetId;
        this.detail = detail;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getAdminId() {
        return adminId;
    }

    public void setAdminId(Long adminId) {
        this.adminId = adminId;
    }

    public String getAdminName() {
        return adminName;
    }

    public void setAdminName(String adminName) {
        this.adminName = adminName;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
