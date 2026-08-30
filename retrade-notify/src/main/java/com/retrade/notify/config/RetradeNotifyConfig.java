package com.retrade.notify.config;

import org.springframework.context.annotation.Configuration;

/**
 * 闲转通知模块（retrade-notify）配置锚点。
 *
 * <p>本模块负责站内信持久化、邮件沙箱（仅写日志不真发）、系统通知，并通过
 * 监听 retrade-common 的领域事件（订单/售后/评价/审核）生成通知。跨模块调用经
 * {@code retrade-common} 接口（NotifyApi 自身实现 + ProductApi/UserApi 只读补全）。</p>
 */
@Configuration
public class RetradeNotifyConfig {
}
