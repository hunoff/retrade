package com.retrade.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;

/**
 * C2C 用户 JWT 配置（独立密钥，与 RuoYi 后台 token 互不干扰）。
 *
 * <p>绑定 {@code retrade.jwt.*}（见 application.yml）。本类由 retrade-user 上移到 retrade-common，
 * 供交易/消息等模块的 WebSocket 握手等场景复用同一密钥解析 memberId。</p>
 *
 * <h3>密钥来源（按 profile 分层）</h3>
 * <ul>
 *   <li><b>生产</b>：环境变量 {@code RETRADE_JWT_SECRET}，
 *       由部署平台 / Secret 管理注入；未注入则应用启动失败（fail-fast）</li>
 *   <li><b>本地开发</b>：{@code application-dev.yml} 里的本地开发值</li>
 *   <li><b>测试</b>：{@code application-test.yml} 里的测试值</li>
 * </ul>
 *
 * <p><b>为什么不在代码里写默认值：</b>硬编码密钥会随源码进入 Git 历史，
 * 即使后续删除也仍可追溯。真实密钥只应存在于部署平台的 Secret 管理中，
 * 仓库里只保留占位符。开发/测试用的弱密钥放在各自的 profile 文件里，
 * 与生产配置物理隔离。</p>
 */
@Component
@ConfigurationProperties(prefix = "retrade.jwt")
public class JwtProperties {

    /** HS256 要求密钥 ≥ 32 字节 */
    private static final int MIN_SECRET_BYTES = 32;

    /**
     * HS256 密钥原文。
     *
     * <p>不设默认值 —— 有意为之。若配置缺失或长度不足，应用应在启动时快速失败，
     * 而不是带着弱密钥跑起来、或等到首次签发 token 才炸。
     * 生产环境通过环境变量 {@code RETRADE_JWT_SECRET} 注入。</p>
     */
    private String secret;

    /** accessToken 有效期（分钟） */
    private long accessTtlMinutes = 120;

    /** refreshToken 有效期（天） */
    private long refreshTtlDays = 7;

    /**
     * 启动校验：密钥必须存在且满足长度要求。
     *
     * <p>用 {@code @PostConstruct} 而不是在使用时才校验 —— 密钥配错应该在启动时
     * 立刻暴露，而不是等用户登录失败才排查。这条报错信息会直接出现在启动日志里。</p>
     */
    @PostConstruct
    public void validate() {
        if (!StringUtils.hasText(secret)) {
            throw new IllegalStateException(
                    "JWT 密钥未配置。请设置环境变量 RETRADE_JWT_SECRET，"
                            + "或在对应 profile 的配置文件中配置 retrade.jwt.secret。"
                            + "（生产环境务必使用环境变量 / Secret 管理，不要写进代码仓库）");
        }
        int len = secret.getBytes(StandardCharsets.UTF_8).length;
        if (len < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT 密钥长度不足：HS256 要求至少 " + MIN_SECRET_BYTES + " 字节，当前 " + len + " 字节。");
        }
    }

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public long getAccessTtlMinutes() {
        return accessTtlMinutes;
    }

    public void setAccessTtlMinutes(long accessTtlMinutes) {
        this.accessTtlMinutes = accessTtlMinutes;
    }

    public long getRefreshTtlDays() {
        return refreshTtlDays;
    }

    public void setRefreshTtlDays(long refreshTtlDays) {
        this.refreshTtlDays = refreshTtlDays;
    }
}
