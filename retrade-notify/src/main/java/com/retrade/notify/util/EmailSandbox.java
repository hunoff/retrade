package com.retrade.notify.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 邮件沙箱（M4 步骤3）。
 *
 * <p>沙箱环境不接真实邮件服务，仅把待发邮件以日志形式记录，便于联调观察；
 * 任何异常都被吞掉，确保站内信落库不受邮件子系统故障影响（降级）。</p>
 */
@Component
public class EmailSandbox {

    private static final Logger log = LoggerFactory.getLogger(EmailSandbox.class);

    /** 记录一封“待发邮件”（沙箱仅日志，不真发） */
    public void send(Long memberId, String title, String content) {
        try {
            log.info("[EMAIL-SANDBOX] to=member:{} title={} content={}", memberId, title, content);
        } catch (Exception e) {
            log.warn("[EMAIL-SANDBOX] 记录失败（已降级忽略）: {}", e.getMessage());
        }
    }
}
