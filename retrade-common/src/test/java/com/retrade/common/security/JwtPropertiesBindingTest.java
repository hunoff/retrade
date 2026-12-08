package com.retrade.common.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证 @ConfigurationProperties 与 @Value 混用时 secret 能否正确绑定。
 *
 * <p>这是个真实的坑：JwtProperties 同时用了
 * {@code @ConfigurationProperties(prefix = "retrade.jwt")} 和
 * {@code @Value("${retrade.jwt.secret:}")}。如果绑定顺序不对，
 * secret 可能被覆盖成空字符串，导致启动校验误报「密钥未配置」。</p>
 *
 * <p>用 ApplicationContextRunner 只装配配置相关组件，避开模块间的 Bean 依赖。</p>
 */
class JwtPropertiesBindingTest {

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties
    static class PropsConfig {
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(PropsConfig.class)
            .withBean(JwtProperties.class);

    @Test
    @DisplayName("retrade.jwt.secret 能正确绑定到字段")
    void secretShouldBindFromProperties() {
        runner.withPropertyValues("retrade.jwt.secret=retrade-binding-test-secret-value-32bytes-long")
                .run(ctx -> {
                    assertThat(ctx).hasNotFailed();
                    JwtProperties props = ctx.getBean(JwtProperties.class);
                    assertThat(props.getSecret())
                            .as("secret 未正确绑定 —— @Value 与 @ConfigurationProperties 可能冲突")
                            .isEqualTo("retrade-binding-test-secret-value-32bytes-long");
                });
    }

    @Test
    @DisplayName("绑定顺序正确：@Value 不会把 secret 覆盖成空")
    void valueShouldNotOverrideConfigurationProperties() {
        runner.withPropertyValues("retrade.jwt.secret=retrade-binding-test-secret-value-32bytes-long")
                .run(ctx -> {
                    JwtProperties props = ctx.getBean(JwtProperties.class);
                    assertThat(props.getSecret()).isNotBlank();
                });
    }

    @Test
    @DisplayName("ttl 配置项正常绑定")
    void ttlPropsShouldBind() {
        runner.withPropertyValues(
                        "retrade.jwt.secret=retrade-binding-test-secret-value-32bytes-long",
                        "retrade.jwt.access-ttl-minutes=90",
                        "retrade.jwt.refresh-ttl-days=3")
                .run(ctx -> {
                    JwtProperties props = ctx.getBean(JwtProperties.class);
                    assertThat(props.getAccessTtlMinutes()).isEqualTo(90L);
                    assertThat(props.getRefreshTtlDays()).isEqualTo(3L);
                });
    }

    @Test
    @DisplayName("未配置 secret → 上下文启动即失败（fail-fast，不带弱密钥运行）")
    void missingSecretShouldFailFast() {
        runner.run(ctx -> {
            // 期望：上下文启动失败，且失败原因是密钥缺失/长度不足
            assertThat(ctx).hasFailed();
            assertThat(ctx.getStartupFailure())
                    .hasRootCauseInstanceOf(IllegalStateException.class);
            assertThat(rootMessage(ctx.getStartupFailure()))
                    .contains("RETRADE_JWT_SECRET");
        });
    }

    private static String rootMessage(Throwable t) {
        Throwable root = t;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        return String.valueOf(root.getMessage());
    }
}
