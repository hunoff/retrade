-- =============================================================
-- 闲转 M5 步骤3 · 索引命中验证脚本（针对 dev 库 `retrade`）
-- ⚠️ 前置：dev 库 `retrade` 须已应用 V1.07 索引。当前 `retrade` 与 Flyway 失同步（缺
--    `wallet_transactions` 表、缺 V1.07 索引），直接跑本脚本会 100% 全表扫描——这是 dev
--    schema 问题，不是索引设计问题。验证索引设计请改用 `sql/perf_explain_retrade_test.sql`
--    + `sql/perf_seed_retrade_test.sql`（对 Flyway 全集已建的 `retrade_test` 验证）。
-- 用法(Git Bash):  mysql -uroot -p123456 retrade < sql/perf_explain.sql
-- 关注点: 每张表的 EXPLAIN 结果应满足
--   - type 为 const / ref / range（不应出现 ALL 全表扫描）
--   - key  命中本脚本新增的索引（idx_product / idx_member_created /
--          idx_seller_status / idx_user_created / idx_user_status /
--          idx_receiver_created 等）
--   - rows 为小范围
-- 真正的 P95 时延需配合压测工具(JMeter/Gatling/并发脚本)对 dev 库施压，
-- 本脚本只验证「索引是否被优化器选中」，是性能达标的前置证据。
-- =============================================================

USE retrade;

-- 1) 商品评价列表（商品详情页）
EXPLAIN SELECT * FROM review WHERE product_id = 1 ORDER BY created_at DESC LIMIT 20;

-- 2) 用户通知列表（按时间倒序分页）
EXPLAIN SELECT * FROM notification WHERE member_id = 1 ORDER BY created_at DESC LIMIT 20;

-- 3) 卖家中心「我的商品」按状态筛选
EXPLAIN SELECT * FROM product WHERE seller_id = 1 AND status = 2 ORDER BY created_at DESC LIMIT 20;

-- 4) 我的资金流水（大表，按时间倒序分页）
EXPLAIN SELECT * FROM wallet_transactions WHERE user_id = 1 ORDER BY created_at DESC LIMIT 20;

-- 5) 商品维度订单（售后/统计）
EXPLAIN SELECT * FROM orders WHERE product_id = 1 ORDER BY created_at DESC LIMIT 20;

-- 6) 我的支付记录按状态
EXPLAIN SELECT * FROM payment WHERE user_id = 1 AND status = 2;

-- 7) 我的退款申请按状态
EXPLAIN SELECT * FROM after_sale WHERE user_id = 1 AND status = 0;

-- 8) 跨会话「发给我的消息」按时间检索（大表）
EXPLAIN SELECT * FROM message WHERE receiver_id = 1 ORDER BY created_at DESC LIMIT 20;

-- 9) 回归：买家订单按状态（V1.00 已有 idx_buyer_status）
EXPLAIN SELECT * FROM orders WHERE buyer_id = 1 AND status = 3;

-- 10) 回归：通知按用户+已读（V1.06 后 idx_user_read 实为 member_id,is_read）
EXPLAIN SELECT * FROM notification WHERE member_id = 1 AND is_read = 0;
