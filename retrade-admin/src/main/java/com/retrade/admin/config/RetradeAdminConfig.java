package com.retrade.admin.config;

import org.springframework.context.annotation.Configuration;

/**
 * 闲转管理后台模块（retrade-admin）配置锚点。
 *
 * <p>本模块承载 {@code /api/v1/admin/**} 全部端点（用户封禁、商品审核 BR6、订单仲裁、数据看板）。
 * 所有端点统一标注 {@code @RequireAdmin}（retrade-common 的 AdminAuthAspect 校验 member.role=2），
 * 跨模块能力（CreditApi/NotifyApi/ReviewApi/PaymentApi/OrderApi）由 retrade-common 契约在各自模块实现。</p>
 */
@Configuration
public class RetradeAdminConfig {
}
