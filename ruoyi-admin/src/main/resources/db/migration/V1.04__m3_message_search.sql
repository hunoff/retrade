-- M3 沟通与搜索：会话 / 私信 / 商品咨询 + 商品冗余信用快照
-- 依赖 V1.00（product 主表已建），本脚本在其后执行。

-- ===== 会话 =====
CREATE TABLE IF NOT EXISTS `conversation` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_a`     BIGINT UNSIGNED NOT NULL COMMENT '参与方1',
  `user_b`     BIGINT UNSIGNED NOT NULL COMMENT '参与方2',
  `last_msg`   VARCHAR(255) DEFAULT NULL COMMENT '最后一条消息摘要',
  `last_at`    DATETIME(3) DEFAULT NULL,
  `deleted`    TINYINT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pair` (`user_a`,`user_b`),
  KEY `idx_user_a` (`user_a`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会话 🟠P1';

-- ===== 私信消息 =====
CREATE TABLE IF NOT EXISTS `message` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `conversation_id` BIGINT UNSIGNED NOT NULL,
  `sender_id`     BIGINT UNSIGNED NOT NULL,
  `receiver_id`   BIGINT UNSIGNED NOT NULL,
  `content`       VARCHAR(1000) NOT NULL COMMENT '文本;图片走URL',
  `type`          TINYINT NOT NULL DEFAULT 0 COMMENT '0文本 1图片 2商品引用 3系统',
  `ref_product_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '商品引用外键(可空)',
  `is_read`       TINYINT NOT NULL DEFAULT 0 COMMENT '0未读 1已读',
  `deleted`       TINYINT NOT NULL DEFAULT 0,
  `created_at`    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_conversation` (`conversation_id`,`created_at`),
  KEY `idx_receiver_unread` (`receiver_id`,`is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='私信消息 🟠P1';

-- ===== 商品异步咨询（公开可溯，挂在商品页）=====
CREATE TABLE IF NOT EXISTS `product_inquiry` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `product_id` BIGINT UNSIGNED NOT NULL COMMENT 'FK->product.id',
  `user_id`    BIGINT UNSIGNED NOT NULL COMMENT '提问者 member.id',
  `parent_id`  BIGINT UNSIGNED DEFAULT NULL COMMENT '回复所引用的咨询 id(自关联,可空)',
  `content`    VARCHAR(1000) NOT NULL COMMENT '咨询/回复内容(敏感词过滤)',
  `deleted`    TINYINT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_product` (`product_id`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品异步咨询 🟠P1';

-- ===== product 冗余卖家信用快照（搜索 credit 排序免 JOIN user 表）=====
-- 默认 100（BR5 初始信用）；M4 信用变动时回写同步。
ALTER TABLE `product`
  ADD COLUMN `seller_credit_snapshot` INT NOT NULL DEFAULT 100 COMMENT '卖家信用快照(搜索credit排序用, M4回写)'
  AFTER `status`;
