-- M2 协调点：虚拟账户资金流水（账本）表
-- 满足 BR1「确认收货担保打款给卖家」的资金留痕与可追溯。
-- 仅追加写入，不维护余额快照（balance_after 可空，后续如需实时余额再补)。

CREATE TABLE IF NOT EXISTS `wallet_transactions` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`      BIGINT UNSIGNED NOT NULL COMMENT '资金变动方 FK->member.id',
  `order_id`     BIGINT UNSIGNED DEFAULT NULL COMMENT '关联订单 FK->orders.id',
  `direction`    TINYINT NOT NULL COMMENT '1收入 2支出 3冻结(预留)',
  `amount`       DECIMAL(10,2) NOT NULL COMMENT '变动金额(始终为正)',
  `balance_after` DECIMAL(12,2) DEFAULT NULL COMMENT '变动后余额(本期不强制)',
  `ref_no`       VARCHAR(32) DEFAULT NULL COMMENT '关联单号 payment_no/after_no/settle_no',
  `ref_type`     VARCHAR(20) DEFAULT NULL COMMENT 'PAY/REFUND/SETTLE',
  `remark`       VARCHAR(255) DEFAULT NULL,
  `deleted`      TINYINT NOT NULL DEFAULT 0,
  `created_at`   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_order` (`order_id`),
  KEY `idx_ref` (`ref_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='虚拟账户资金流水(账本) 🔴P0';
