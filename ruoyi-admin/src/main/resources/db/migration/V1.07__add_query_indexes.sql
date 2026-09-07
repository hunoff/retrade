-- =============================================================
-- 闲转(Retrade) M5 步骤3 · 性能调优：补齐高频查询二级索引
-- 数据库: retrade / retrade_test | MySQL 8.0 InnoDB | utf8mb4
-- 设计依据: docs/闲转M5质量与压测工作与步骤梳理.md §步骤3
-- 目标: 消除读多路径的全表扫描，支撑读 P95 < 300ms / 写 P95 < 500ms
-- 说明:
--   - 仅 ADD INDEX，不删已有索引（如 review.idx_reviewee / orders.idx_buyer_status
--     等已覆盖的索引保持不动，避免回归）。
--   - Flyway 对每张表仅执行一次，无需 IF NOT EXISTS 守卫。
--   - notification 的 member_id 由 V1.06 由 user_id 更名而来，
--     idx_user_read 实际已变为 (member_id, is_read)，本脚本补 (member_id, created_at)。
-- =============================================================
SET NAMES utf8mb4;

-- ===== 评价域：按商品查评价（商品详情页评价列表）=====
-- 此前仅有 uk_order(order_id) 与 idx_reviewee(reviewee_id)
ALTER TABLE `review`
  ADD INDEX `idx_product` (`product_id`);

-- ===== 通知域：按用户拉取通知列表（按时间倒序分页）=====
-- 此前仅有 idx_user_read(member_id, is_read)；列表需按 created_at 排序游标
ALTER TABLE `notification`
  ADD INDEX `idx_member_created` (`member_id`, `created_at`);

-- ===== 商品域：卖家中心「我的商品」按状态筛选 =====
-- 此前仅有 idx_seller(seller_id) 单列；筛选常带 status
ALTER TABLE `product`
  ADD INDEX `idx_seller_status` (`seller_id`, `status`);

-- ===== 虚拟账户：我的资金流水按时间倒序分页（大表）=====
-- 此前仅有 idx_user(user_id) 单列
ALTER TABLE `wallet_transactions`
  ADD INDEX `idx_user_created` (`user_id`, `created_at`);

-- ===== 交易域：按商品查订单（商品维度售后/统计）=====
-- 此前仅有 idx_buyer_status / idx_seller_status / idx_status_created
ALTER TABLE `orders`
  ADD INDEX `idx_product` (`product_id`);

-- ===== 支付域：我的支付记录按状态筛选（大表）=====
-- 此前仅有 uk_order(order_id) 与 idx_status(status)
ALTER TABLE `payment`
  ADD INDEX `idx_user_status` (`user_id`, `status`);

-- ===== 售后域：我的退款申请按状态筛选 =====
-- 此前仅有 idx_order(order_id)
ALTER TABLE `after_sale`
  ADD INDEX `idx_user_status` (`user_id`, `status`);

-- ===== 沟通域：跨会话「发给我的消息」按时间检索（大表）=====
-- 此前仅有 idx_conversation(conversation_id, created_at) 与 idx_receiver_unread
ALTER TABLE `message`
  ADD INDEX `idx_receiver_created` (`receiver_id`, `created_at`);
