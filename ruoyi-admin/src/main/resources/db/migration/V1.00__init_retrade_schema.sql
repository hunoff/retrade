-- =============================================================
-- 闲转(Retrade) 业务库初始化 · Flyway V1
-- 数据库: retrade | MySQL 8.0 InnoDB | utf8mb4
-- 说明: 21 张业务表。平台 C2C 用户表命名为 member（避免与
--      RuoYi 自带的 sys_user 管理员表冲突）；仅 admin_id 系列
--      外键指向 RuoYi 的 sys_user(RBAC/后台管理员)。
-- 配套: 还需先导入 RuoYi 的 sql/ry_20260417.sql + sql/quartz.sql
-- =============================================================
SET NAMES utf8mb4;

-- ============ 用户域 (P0/P1) ============

-- 平台用户/账户主表 (C2C 买家=卖家同表; 后台管理员走 RuoYi sys_user)
CREATE TABLE `member` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `username`      VARCHAR(64)  NOT NULL COMMENT '登录名(唯一)',
  `phone`         VARCHAR(20)  DEFAULT NULL COMMENT '手机号(唯一)',
  `email`         VARCHAR(128) DEFAULT NULL COMMENT '邮箱(唯一)',
  `password`      VARCHAR(100) NOT NULL COMMENT 'BCrypt 加密密文',
  `nickname`      VARCHAR(50)  NOT NULL COMMENT '昵称',
  `avatar`        VARCHAR(255) DEFAULT NULL COMMENT '头像 URL(MinIO/CDN)',
  `credit_score`  INT NOT NULL DEFAULT 100 COMMENT '信用分,初始100,违规扣减(BR5)',
  `role`          TINYINT NOT NULL DEFAULT 0 COMMENT '0普通用户 1认证商家',
  `status`        TINYINT NOT NULL DEFAULT 1 COMMENT '0禁用 1正常',
  `last_login_at` DATETIME(3) DEFAULT NULL,
  `deleted`       TINYINT NOT NULL DEFAULT 0,
  `created_at`    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_phone` (`phone`),
  UNIQUE KEY `uk_email` (`email`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='平台用户主表 🔴P0';

-- 收货地址
CREATE TABLE `user_address` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`    BIGINT UNSIGNED NOT NULL COMMENT 'FK->member.id',
  `receiver`   VARCHAR(50)  NOT NULL COMMENT '收货人',
  `phone`      VARCHAR(20)  NOT NULL COMMENT '收货电话',
  `province`   VARCHAR(50)  NOT NULL,
  `city`       VARCHAR(50)  NOT NULL,
  `district`   VARCHAR(50)  NOT NULL,
  `detail`     VARCHAR(255) NOT NULL COMMENT '详细地址',
  `is_default` TINYINT NOT NULL DEFAULT 0 COMMENT '0否 1默认',
  `deleted`    TINYINT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收货地址 🔴P0';

-- 第三方登录绑定(预留 P1)
CREATE TABLE `user_oauth` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT UNSIGNED NOT NULL COMMENT 'FK->member.id',
  `provider`    VARCHAR(20)  NOT NULL COMMENT 'wechat/qq',
  `open_id`     VARCHAR(128) NOT NULL COMMENT '第三方 openid',
  `union_id`    VARCHAR(128) DEFAULT NULL,
  `deleted`     TINYINT NOT NULL DEFAULT 0,
  `created_at`  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_provider_openid` (`provider`,`open_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='第三方登录绑定 🟠P1';

-- 信用分变动流水
CREATE TABLE `user_credit_log` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`    BIGINT UNSIGNED NOT NULL COMMENT 'FK->member.id',
  `change`     INT NOT NULL COMMENT '变动值,可负',
  `balance`    INT NOT NULL COMMENT '变动后余额',
  `reason`     VARCHAR(100) NOT NULL COMMENT '评价/违规/申诉成功等',
  `ref_type`   VARCHAR(20) DEFAULT NULL COMMENT '关联对象类型 order/review',
  `ref_id`     BIGINT UNSIGNED DEFAULT NULL,
  `deleted`    TINYINT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信用分流水 🟠P1';

-- ============ 商品域 (P0/P1) ============

-- 类目(自关联树)
CREATE TABLE `category` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `parent_id`  BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0表示一级类目',
  `name`       VARCHAR(50)  NOT NULL,
  `level`      TINYINT NOT NULL COMMENT '1一级 2二级',
  `sort`       INT NOT NULL DEFAULT 0 COMMENT '排序权重',
  `deleted`    TINYINT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品类目 🔴P0';

-- 商品主表
CREATE TABLE `product` (
  `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `seller_id`      BIGINT UNSIGNED NOT NULL COMMENT 'FK->member.id',
  `category_id`    BIGINT UNSIGNED NOT NULL COMMENT 'FK->category.id(二级)',
  `title`          VARCHAR(100) NOT NULL COMMENT '标题(敏感词过滤)',
  `description`    TEXT COMMENT '详情(BR4:≤2000字)',
  `condition_level` TINYINT NOT NULL COMMENT '1全新 2几乎全新 3轻微使用 4明显使用 5报废',
  `price`          DECIMAL(10,2) NOT NULL COMMENT '售价(元)',
  `original_price` DECIMAL(10,2) DEFAULT NULL COMMENT '原价(选填)',
  `stock`          INT NOT NULL DEFAULT 1 COMMENT '库存(本期多为1)',
  `status`         TINYINT NOT NULL DEFAULT 0 COMMENT '0草稿 1待审核 2已上架 3已下架 4已售罄 5违规封禁(BR状态机)',
  `view_count`     INT NOT NULL DEFAULT 0 COMMENT '浏览量(Redis计数回写)',
  `fav_count`      INT NOT NULL DEFAULT 0 COMMENT '收藏数',
  `cover_image`    VARCHAR(255) DEFAULT NULL COMMENT '封面图URL(取images[0])',
  `deleted`        TINYINT NOT NULL DEFAULT 0,
  `created_at`     DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`     DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_seller` (`seller_id`),
  KEY `idx_category_status` (`category_id`,`status`),
  KEY `idx_status_created` (`status`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品主表 🔴P0';

-- 商品图片(≤9张,BR4)
CREATE TABLE `product_image` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `product_id` BIGINT UNSIGNED NOT NULL COMMENT 'FK->product.id',
  `url`        VARCHAR(255) NOT NULL COMMENT '图片URL(MinIO/CDN)',
  `sort`       INT NOT NULL DEFAULT 0 COMMENT '展示顺序',
  `deleted`    TINYINT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_product` (`product_id`,`sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品图片 🔴P0';

-- 收藏/心愿单
CREATE TABLE `product_favorite` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`    BIGINT UNSIGNED NOT NULL COMMENT 'FK->member.id',
  `product_id` BIGINT UNSIGNED NOT NULL COMMENT 'FK->product.id',
  `deleted`    TINYINT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_product` (`user_id`,`product_id`),
  KEY `idx_product` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收藏 🔴P0';

-- 商品审核/封禁留痕
CREATE TABLE `product_audit_log` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `product_id` BIGINT UNSIGNED NOT NULL COMMENT 'FK->product.id',
  `admin_id`   BIGINT UNSIGNED DEFAULT NULL COMMENT 'FK->sys_user.id(role=1, RuoYi后台管理员)',
  `action`     VARCHAR(20) NOT NULL COMMENT 'approve/reject/ban/off_shelf',
  `reason`     VARCHAR(255) DEFAULT NULL COMMENT '违规原因(BR6留痕)',
  `deleted`    TINYINT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_product` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品审核留痕 🟠P1';

-- ============ 交易域 (P0) ============

-- 购物车
CREATE TABLE `cart_item` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`    BIGINT UNSIGNED NOT NULL COMMENT 'FK->member.id',
  `product_id` BIGINT UNSIGNED NOT NULL COMMENT 'FK->product.id',
  `quantity`   INT NOT NULL DEFAULT 1,
  `deleted`    TINYINT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_product` (`user_id`,`product_id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车 🔴P0';

-- 订单主表
CREATE TABLE `orders` (
  `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_no`         VARCHAR(32) NOT NULL COMMENT '业务订单号(雪花/时间序列,不暴露id)',
  `buyer_id`         BIGINT UNSIGNED NOT NULL COMMENT 'FK->member.id',
  `seller_id`        BIGINT UNSIGNED NOT NULL COMMENT 'FK->member.id',
  `product_id`       BIGINT UNSIGNED NOT NULL COMMENT 'FK->product.id(本期一单一品,BR2)',
  `quantity`         INT NOT NULL DEFAULT 1,
  `amount`           DECIMAL(10,2) NOT NULL COMMENT '订单金额=price*quantity',
  `status`           TINYINT NOT NULL DEFAULT 0 COMMENT '0待付款 1待发货 2待收货 3已完成 4已取消 5退款中 6退款完成(BR状态机)',
  `address_snapshot` VARCHAR(512) NOT NULL COMMENT '下单时收货地址快照(JSON)',
  `paid_at`          DATETIME(3) DEFAULT NULL COMMENT '支付时间',
  `expire_at`        DATETIME(3) DEFAULT NULL COMMENT '待付款过期时间(BR3:30分钟)',
  `finished_at`      DATETIME(3) DEFAULT NULL COMMENT '确认收货时间',
  `deleted`          TINYINT NOT NULL DEFAULT 0,
  `created_at`       DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`       DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_buyer_status` (`buyer_id`,`status`),
  KEY `idx_seller_status` (`seller_id`,`status`),
  KEY `idx_status_created` (`status`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单主表 🔴P0';

-- 订单明细(预留多商品/退货明细)
CREATE TABLE `order_item` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_id`    BIGINT UNSIGNED NOT NULL COMMENT 'FK->orders.id',
  `product_id`  BIGINT UNSIGNED NOT NULL COMMENT 'FK->product.id',
  `title`       VARCHAR(100) NOT NULL COMMENT '商品标题快照',
  `price`       DECIMAL(10,2) NOT NULL COMMENT '成交单价快照',
  `quantity`    INT NOT NULL DEFAULT 1,
  `cover_image` VARCHAR(255) DEFAULT NULL COMMENT '封面图快照',
  `deleted`     TINYINT NOT NULL DEFAULT 0,
  `created_at`  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细 🔴P0';

-- 物流
CREATE TABLE `order_logistics` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_id`    BIGINT UNSIGNED NOT NULL COMMENT 'FK->orders.id',
  `company`     VARCHAR(50) DEFAULT NULL COMMENT '物流公司',
  `tracking_no` VARCHAR(64) DEFAULT NULL COMMENT '运单号',
  `status`      TINYINT NOT NULL DEFAULT 0 COMMENT '0待揽收 1运输中 2已签收',
  `deleted`     TINYINT NOT NULL DEFAULT 0,
  `created_at`  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物流信息 🔴P0';

-- 售后/退款申请
CREATE TABLE `after_sale` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `after_no`      VARCHAR(32) NOT NULL COMMENT '售后单号',
  `order_id`      BIGINT UNSIGNED NOT NULL COMMENT 'FK->orders.id',
  `user_id`       BIGINT UNSIGNED NOT NULL COMMENT '申请人(买家) FK->member.id',
  `type`          TINYINT NOT NULL COMMENT '1仅退款 2退货退款',
  `reason`        VARCHAR(255) NOT NULL COMMENT '退款原因',
  `status`        TINYINT NOT NULL DEFAULT 0 COMMENT '0待处理 1卖家同意 2平台仲裁中 3已完成 4已驳回',
  `refund_amount` DECIMAL(10,2) NOT NULL COMMENT '退款金额',
  `deleted`       TINYINT NOT NULL DEFAULT 0,
  `created_at`    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_after_no` (`after_no`),
  KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='售后退款 🔴P0';

-- 订单状态变更日志(状态机留痕)
CREATE TABLE `order_status_log` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_id`    BIGINT UNSIGNED NOT NULL COMMENT 'FK->orders.id',
  `from_status` TINYINT DEFAULT NULL,
  `to_status`   TINYINT NOT NULL,
  `operator`    VARCHAR(32) DEFAULT NULL COMMENT 'buyer/seller/system/admin',
  `remark`      VARCHAR(255) DEFAULT NULL,
  `deleted`     TINYINT NOT NULL DEFAULT 0,
  `created_at`  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单状态日志 🔴P0';

-- ============ 支付域 (P0) ============

-- 支付单
CREATE TABLE `payment` (
  `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `payment_no`     VARCHAR(32) NOT NULL COMMENT '支付流水号(幂等键)',
  `order_id`       BIGINT UNSIGNED NOT NULL COMMENT 'FK->orders.id',
  `order_no`       VARCHAR(32) NOT NULL COMMENT 'FK->orders.order_no',
  `user_id`        BIGINT UNSIGNED NOT NULL COMMENT '付款人(买家) FK->member.id',
  `channel`        VARCHAR(20) NOT NULL COMMENT 'sandbox/alipay/wechat/stripe(预留真实渠道)',
  `amount`         DECIMAL(10,2) NOT NULL COMMENT '支付金额',
  `status`         TINYINT NOT NULL DEFAULT 0 COMMENT '0待支付 1支付中 2已支付 3失败 4已退款(BR资金幂等)',
  `paid_at`        DATETIME(3) DEFAULT NULL,
  `callback_body`  TEXT DEFAULT NULL COMMENT '渠道异步回调原文(幂等去重,BR7)',
  `deleted`        TINYINT NOT NULL DEFAULT 0,
  `created_at`     DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`     DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_payment_no` (`payment_no`),
  UNIQUE KEY `uk_order` (`order_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付单 🔴P0';

-- 退款单
CREATE TABLE `payment_refund` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `refund_no`   VARCHAR(32) NOT NULL COMMENT '退款流水号',
  `payment_id`  BIGINT UNSIGNED NOT NULL COMMENT 'FK->payment.id',
  `order_id`    BIGINT UNSIGNED NOT NULL COMMENT 'FK->orders.id',
  `amount`      DECIMAL(10,2) NOT NULL COMMENT '退款金额',
  `status`      TINYINT NOT NULL DEFAULT 0 COMMENT '0处理中 1成功 2失败',
  `deleted`     TINYINT NOT NULL DEFAULT 0,
  `created_at`  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_refund_no` (`refund_no`),
  KEY `idx_payment` (`payment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退款单 🔴P0';

-- ============ 沟通域 (P1) ============

-- 会话
CREATE TABLE `conversation` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_a`     BIGINT UNSIGNED NOT NULL COMMENT '参与方1 FK->member.id',
  `user_b`     BIGINT UNSIGNED NOT NULL COMMENT '参与方2 FK->member.id',
  `last_msg`   VARCHAR(255) DEFAULT NULL COMMENT '最后一条消息摘要',
  `last_at`    DATETIME(3) DEFAULT NULL,
  `deleted`    TINYINT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pair` (`user_a`,`user_b`),
  KEY `idx_user_a` (`user_a`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会话 🟠P1';

-- 私信消息
CREATE TABLE `message` (
  `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `conversation_id` BIGINT UNSIGNED NOT NULL COMMENT 'FK->conversation.id',
  `sender_id`       BIGINT UNSIGNED NOT NULL COMMENT 'FK->member.id',
  `receiver_id`     BIGINT UNSIGNED NOT NULL COMMENT 'FK->member.id',
  `content`         VARCHAR(1000) NOT NULL COMMENT '文本;图片走URL',
  `type`            TINYINT NOT NULL DEFAULT 0 COMMENT '0文本 1图片 2商品引用 3系统',
  `ref_product_id`  BIGINT UNSIGNED DEFAULT NULL COMMENT '商品引用外键(可空) FK->product.id',
  `is_read`         TINYINT NOT NULL DEFAULT 0 COMMENT '0未读 1已读(P1不含已读回执可留空)',
  `deleted`         TINYINT NOT NULL DEFAULT 0,
  `created_at`      DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`      DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_conversation` (`conversation_id`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='私信消息 🟠P1';

-- ============ 评价与通知域 (P1) ============

-- 评价
CREATE TABLE `review` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `order_id`      BIGINT UNSIGNED NOT NULL COMMENT 'FK->orders.id',
  `product_id`    BIGINT UNSIGNED NOT NULL COMMENT 'FK->product.id',
  `reviewer_id`   BIGINT UNSIGNED NOT NULL COMMENT '评价人(买家) FK->member.id',
  `reviewee_id`   BIGINT UNSIGNED NOT NULL COMMENT '被评价人(卖家) FK->member.id',
  `rating`        TINYINT NOT NULL COMMENT '1-5星',
  `content`       VARCHAR(500) DEFAULT NULL COMMENT '评价内容',
  `tags`          VARCHAR(100) DEFAULT NULL COMMENT '标签(描述相符/发货快等)',
  `deleted`       TINYINT NOT NULL DEFAULT 0,
  `created_at`    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order` (`order_id`),
  KEY `idx_reviewee` (`reviewee_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价 🟠P1';

-- 站内通知
CREATE TABLE `notification` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`    BIGINT UNSIGNED NOT NULL COMMENT 'FK->member.id',
  `type`       VARCHAR(20) NOT NULL COMMENT 'order/msg/system/review',
  `title`      VARCHAR(100) NOT NULL,
  `content`    VARCHAR(500) DEFAULT NULL,
  `ref_id`     BIGINT UNSIGNED DEFAULT NULL COMMENT '关联业务id',
  `is_read`    TINYINT NOT NULL DEFAULT 0,
  `deleted`    TINYINT NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_user_read` (`user_id`,`is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内通知 🟠P1';

-- ============ 后台审计域 (P1) ============

-- 管理员操作审计
CREATE TABLE `admin_operation_log` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `admin_id`     BIGINT UNSIGNED NOT NULL COMMENT 'FK->sys_user.id(RuoYi后台管理员)',
  `action`       VARCHAR(50) NOT NULL COMMENT 'ban_user/approve_product/arbitrate...',
  `target_type`  VARCHAR(20) NOT NULL COMMENT 'user/product/order',
  `target_id`    BIGINT UNSIGNED NOT NULL,
  `detail`       VARCHAR(500) DEFAULT NULL,
  `deleted`      TINYINT NOT NULL DEFAULT 0,
  `created_at`   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at`   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_admin` (`admin_id`),
  KEY `idx_target` (`target_type`,`target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员审计 🟠P1';
