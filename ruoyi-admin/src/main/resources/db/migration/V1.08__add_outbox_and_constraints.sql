-- =============================================================================
-- V1.08 事务发件箱 + 事件消费幂等表 + 钱包流水唯一约束
-- 企业级第一关（分布式锁 / 分布式事务）：可靠消息最终一致性 + 资金幂等最终防线
-- =============================================================================

-- 事务发件箱：领域事件与业务数据同事务落库，提交后由 OutboxRelay 可靠投递（进程内或 RabbitMQ）
CREATE TABLE IF NOT EXISTS outbox_event (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    aggregate_type VARCHAR(32) DEFAULT NULL COMMENT '聚合类型 order/product/review/after_sale',
    aggregate_id   BIGINT       DEFAULT NULL COMMENT '聚合 id',
    event_type     VARCHAR(64) NOT NULL COMMENT '事件类型（简单类名）',
    payload_json   TEXT         NOT NULL COMMENT '事件业务字段 JSON',
    status         TINYINT      NOT NULL DEFAULT 0 COMMENT '0 待投递 / 1 已投递',
    created_at     DATETIME(3)  DEFAULT CURRENT_TIMESTAMP(3),
    sent_at        DATETIME(3)  DEFAULT NULL,
    PRIMARY KEY (id),
    INDEX idx_outbox_status (status, id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '事务发件箱（可靠消息最终一致性）';

-- 事件消费幂等表：同一事件重投时以 event_key 唯一写入去重（INSERT IGNORE 实现恰好一次处理）
CREATE TABLE IF NOT EXISTS processed_event (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    event_key  VARCHAR(128) NOT NULL COMMENT '事件幂等键，如 review:123 / order:45:paid',
    created_at DATETIME(3)  DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_event_key (event_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '事件消费幂等表';

-- 钱包流水按 (订单, 类型) 唯一：担保打款 SETTLE / 退款 REFUND 每单至多一条。
-- 与支付单状态机共同构成「资金幂等最终防线」——即便多实例并发越过分布式锁，
-- 重复插入也会触发 DuplicateKeyException 被视作已处理，绝不双写账本。
ALTER TABLE wallet_transactions
    ADD UNIQUE KEY uk_wallet_order_reftype (order_id, ref_type);
