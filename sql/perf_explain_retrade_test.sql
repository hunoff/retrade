USE retrade_test;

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
