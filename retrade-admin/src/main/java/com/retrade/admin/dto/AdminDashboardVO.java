package com.retrade.admin.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 管理后台数据看板视图（M4 步骤7）。
 *
 * <p>指标分组：注册用户 / 成交 GMV / 订单 / 纠纷。所有金额单位为元（BigDecimal），
 * 纠纷率 {@code disputes.rate} 为小数（如 0.0211 表示 2.11%）。</p>
 */
@Schema(description = "管理后台数据看板视图（M4 步骤7）")
public class AdminDashboardVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 注册用户指标 */
    @Schema(description = "注册用户指标")
    private RegistrationStat registrations;
    /** 成交 GMV 指标（已支付且未退款） */
    @Schema(description = "成交 GMV 指标（已支付且未退款）")
    private GmvStat gmv;
    /** 订单指标 */
    @Schema(description = "订单指标")
    private OrderStat orders;
    /** 纠纷指标 */
    @Schema(description = "纠纷指标")
    private DisputeStat disputes;
    /** 数据生成时间（ISO 字符串），前端展示「数据截至」用 */
    @Schema(description = "数据生成时间（ISO 字符串），前端展示「数据截至」用")
    private String generatedAt;

    public AdminDashboardVO() {
    }

    public RegistrationStat getRegistrations() {
        return registrations;
    }

    public void setRegistrations(RegistrationStat registrations) {
        this.registrations = registrations;
    }

    public GmvStat getGmv() {
        return gmv;
    }

    public void setGmv(GmvStat gmv) {
        this.gmv = gmv;
    }

    public OrderStat getOrders() {
        return orders;
    }

    public void setOrders(OrderStat orders) {
        this.orders = orders;
    }

    public DisputeStat getDisputes() {
        return disputes;
    }

    public void setDisputes(DisputeStat disputes) {
        this.disputes = disputes;
    }

    public String getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(String generatedAt) {
        this.generatedAt = generatedAt;
    }

    /** 注册用户统计 */
    public static class RegistrationStat implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 累计注册 */
        @Schema(description = "累计注册")
        private long total;
        /** 今日新增 */
        @Schema(description = "今日新增")
        private long today;
        /** 近 7 日新增 */
        @Schema(description = "近 7 日新增")
        private long last7d;

        public RegistrationStat() {
        }

        public RegistrationStat(long total, long today, long last7d) {
            this.total = total;
            this.today = today;
            this.last7d = last7d;
        }

        public long getTotal() {
            return total;
        }

        public void setTotal(long total) {
            this.total = total;
        }

        public long getToday() {
            return today;
        }

        public void setToday(long today) {
            this.today = today;
        }

        public long getLast7d() {
            return last7d;
        }

        public void setLast7d(long last7d) {
            this.last7d = last7d;
        }
    }

    /** 成交 GMV 统计（已支付且未退款） */
    public static class GmvStat implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 累计 GMV */
        @Schema(description = "累计 GMV")
        private BigDecimal total;
        /** 今日 GMV */
        @Schema(description = "今日 GMV")
        private BigDecimal today;

        public GmvStat() {
        }

        public GmvStat(BigDecimal total, BigDecimal today) {
            this.total = total;
            this.today = today;
        }

        public BigDecimal getTotal() {
            return total;
        }

        public void setTotal(BigDecimal total) {
            this.total = total;
        }

        public BigDecimal getToday() {
            return today;
        }

        public void setToday(BigDecimal today) {
            this.today = today;
        }
    }

    /** 订单统计 */
    public static class OrderStat implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 累计订单 */
        @Schema(description = "累计订单")
        private long total;
        /** 今日新增订单 */
        @Schema(description = "今日新增订单")
        private long today;
        /** 待发货（status=1） */
        @Schema(description = "待发货（status=1）")
        private long pendingShipment;
        /** 待收货（status=2） */
        @Schema(description = "待收货（status=2）")
        private long pendingReceipt;

        public OrderStat() {
        }

        public OrderStat(long total, long today, long pendingShipment, long pendingReceipt) {
            this.total = total;
            this.today = today;
            this.pendingShipment = pendingShipment;
            this.pendingReceipt = pendingReceipt;
        }

        public long getTotal() {
            return total;
        }

        public void setTotal(long total) {
            this.total = total;
        }

        public long getToday() {
            return today;
        }

        public void setToday(long today) {
            this.today = today;
        }

        public long getPendingShipment() {
            return pendingShipment;
        }

        public void setPendingShipment(long pendingShipment) {
            this.pendingShipment = pendingShipment;
        }

        public long getPendingReceipt() {
            return pendingReceipt;
        }

        public void setPendingReceipt(long pendingReceipt) {
            this.pendingReceipt = pendingReceipt;
        }
    }

    /** 纠纷统计 */
    public static class DisputeStat implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 涉及纠纷订单数（退款中 + 退款完成） */
        @Schema(description = "涉及纠纷订单数（退款中 + 退款完成）")
        private long refundOrders;
        /** 待处理纠纷（退款中 status=5，等待仲裁） */
        @Schema(description = "待处理纠纷（退款中 status=5，等待仲裁）")
        private long pendingRefund;
        /** 纠纷率（小数，= refundOrders / 累计订单数） */
        @Schema(description = "纠纷率（小数，= refundOrders / 累计订单数）")
        private double rate;

        public DisputeStat() {
        }

        public DisputeStat(long refundOrders, long pendingRefund, double rate) {
            this.refundOrders = refundOrders;
            this.pendingRefund = pendingRefund;
            this.rate = rate;
        }

        public long getRefundOrders() {
            return refundOrders;
        }

        public void setRefundOrders(long refundOrders) {
            this.refundOrders = refundOrders;
        }

        public long getPendingRefund() {
            return pendingRefund;
        }

        public void setPendingRefund(long pendingRefund) {
            this.pendingRefund = pendingRefund;
        }

        public double getRate() {
            return rate;
        }

        public void setRate(double rate) {
            this.rate = rate;
        }
    }
}
