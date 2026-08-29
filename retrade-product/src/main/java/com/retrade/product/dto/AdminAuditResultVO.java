package com.retrade.product.dto;

/**
 * 管理员审核结果视图。
 */
public class AdminAuditResultVO {

    /** 商品 id */
    private Long productId;
    /** 实际执行的动作 */
    private String action;
    /** 审核后商品状态（0草稿 1待审核 2已上架 3已下架 4已售罄 5违规封禁） */
    private Integer newStatus;

    public AdminAuditResultVO() {
    }

    public AdminAuditResultVO(Long productId, String action, Integer newStatus) {
        this.productId = productId;
        this.action = action;
        this.newStatus = newStatus;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public Integer getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(Integer newStatus) {
        this.newStatus = newStatus;
    }
}
