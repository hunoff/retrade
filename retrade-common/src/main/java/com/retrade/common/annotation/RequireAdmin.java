package com.retrade.common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记方法/类需要「平台管理员」权限。
 *
 * <p>由 {@code com.retrade.common.security.AdminAuthAspect} 拦截：从请求属性取 memberId，
 * 调 {@code UserApi.getMemberRole} 校验 {@code member.role == 2}，否则抛
 * {@code BizException(ErrorCode.FORBIDDEN)}（由全局异常处理器统一成 {@code A0003}）。</p>
 *
 * <p>用于 {@code /api/v1/admin/**} 全部端点（用户封禁 / 商品审核 / 订单仲裁 / 数据看板）。</p>
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireAdmin {
}
