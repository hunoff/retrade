package com.retrade.admin.service.impl;

import com.retrade.admin.domain.AdminOpLog;
import com.retrade.admin.mapper.AdminOpLogMapper;
import com.retrade.admin.service.AdminService;
import com.retrade.common.api.ProductApi;
import com.retrade.common.api.UserApi;
import com.retrade.common.api.NotifyApi;
import com.retrade.common.api.dto.AuditResultVO;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.common.event.ProductAuditEvent;
import com.retrade.common.event.RetradeEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 平台管理后台业务实现（M4 步骤5）。
 *
 * <p>商品审核与用户封禁均委托对应域的跨模块契约执行核心动作（状态变更 / 信用 / 库存），
 * 本服务负责「后台专属」职责：写 {@code admin_operation_log} 留痕、发布领域事件触发通知。
 * 与域服务同 Spring 上下文、同 DataSource，{@code @Transactional} 互相加入同一物理事务，原子一致。</p>
 */
@Service
public class AdminServiceImpl implements AdminService {

    private final ProductApi productApi;
    private final UserApi userApi;
    private final NotifyApi notifyApi;
    private final RetradeEventPublisher eventPublisher;
    private final AdminOpLogMapper adminOpLogMapper;

    public AdminServiceImpl(ProductApi productApi,
                            UserApi userApi,
                            NotifyApi notifyApi,
                            RetradeEventPublisher eventPublisher,
                            AdminOpLogMapper adminOpLogMapper) {
        this.productApi = productApi;
        this.userApi = userApi;
        this.notifyApi = notifyApi;
        this.eventPublisher = eventPublisher;
        this.adminOpLogMapper = adminOpLogMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AuditResultVO auditProduct(Long adminId, Long productId, String action, String reason) {
        // 核心动作：状态机校验 + 状态变更 + product_audit_log（在 retrade-product 同事务完成）
        AuditResultVO result = productApi.audit(adminId, productId, action, reason);

        // 后台审计留痕
        String detail = (action == null ? "" : action)
                + (reason != null && !reason.trim().isEmpty() ? ":" + reason.trim() : "");
        insertOpLog(adminId, "audit_product", "product", productId, detail);

        // 触发卖家通知（步骤3 的 EventConsumer 监听 ProductAuditEvent 生成站内信 + WS 推送）
        boolean approved = "approve".equals(action);
        eventPublisher.publish(new ProductAuditEvent(this, productId, result.getSellerId(), action, approved));

        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void banUser(Long adminId, Long userId, int status, String reason) {
        // 委托用户域改 member.status（已含 status∈{0,1} 校验、禁止操作自己、幂等、用户存在校验）
        userApi.updateUserStatus(adminId, userId, status);

        // 后台审计留痕
        String action = status == 0 ? "ban_user" : "unban_user";
        insertOpLog(adminId, action, "user", userId, reason);

        // 向被操作用户发系统通知（步骤3 落库 + WS 实时推送；离线由 GET /notifications?unread=1 补拉）
        String title = status == 0 ? "账号已被封禁" : "账号已解封";
        String content = (reason != null && !reason.trim().isEmpty())
                ? reason.trim()
                : (status == 0 ? "您的账号已被平台封禁" : "您的账号已恢复为正常状态");
        notifyApi.notify(userId, 5, title, content, "user", userId);
    }

    private void insertOpLog(Long adminId, String action, String targetType, Long targetId, String detail) {
        LocalDateTime now = LocalDateTime.now();
        AdminOpLog log = new AdminOpLog();
        log.setAdminId(adminId);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setDetail(detail);
        log.setDeleted(0);
        log.setCreatedAt(now);
        log.setUpdatedAt(now);
        adminOpLogMapper.insert(log);
    }
}
