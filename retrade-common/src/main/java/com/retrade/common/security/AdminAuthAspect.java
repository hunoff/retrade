package com.retrade.common.security;

import com.retrade.common.annotation.RequireAdmin;
import com.retrade.common.api.UserApi;
import com.retrade.common.core.domain.MemberRole;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.Objects;

/**
 * 管理员 RBAC 切面（进程内，单 JVM 一致）。
 *
 * <p>拦截所有被 {@link RequireAdmin} 标注的端点：优先从 {@code JwtAuthFilter} 写入的
 * {@code request.getAttribute("memberId")} 取当前会员，再经 {@link UserApi#getMemberRole}
 * 取角色码校验是否为 {@link MemberRole#ADMIN}；未登录 → {@code UNAUTHORIZED}，
 * 非管理员 → {@code FORBIDDEN(A0003)}。</p>
 *
 * <p>依赖 {@code spring-boot-starter-aop}（已在 retrade-common 声明）。写在 common 而非各业务模块，
 * 保证任意模块内的 {@code @RequireAdmin} 端点都能被统一校验。</p>
 */
@Aspect
@Component
public class AdminAuthAspect {

    private final UserApi userApi;

    public AdminAuthAspect(UserApi userApi) {
        this.userApi = userApi;
    }

    @Around("@annotation(com.retrade.common.annotation.RequireAdmin)")
    public Object check(ProceedingJoinPoint joinPoint) throws Throwable {
        Long memberId = currentMemberId();
        if (memberId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        Integer role = userApi.getMemberRole(memberId);
        if (!Objects.equals(role, MemberRole.ADMIN.getCode())) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        return joinPoint.proceed();
    }

    private Long currentMemberId() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return null;
        }
        Object value = attrs.getAttribute("memberId", RequestAttributes.SCOPE_REQUEST);
        return value instanceof Long ? (Long) value : null;
    }
}
