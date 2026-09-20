package com.retrade.trade.dto;

import java.io.Serializable;

/**
 * 我的订单查询入参（《P0 接口契约》§5 扩展：订单列表）。
 *
 * <p>用于 {@code GET /api/v1/orders}，仅返回当前登录用户作为买家或卖家的订单。</p>
 */
public class OrderQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 页码，从 1 开始，默认 1 */
    private int page = 1;
    /** 每页条数，默认 10 */
    private int size = 10;
    /** 订单状态筛选（可选）：0 待付款 / 1 待发货 / 2 待收货 / 3 已完成 / 4 已取消 / 5 退款中 / 6 已关闭 */
    private Integer status;
    /** 角色筛选（可选）：buyer=我买的 / seller=我卖的 / 不传或 all=全部 */
    private String role;

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
