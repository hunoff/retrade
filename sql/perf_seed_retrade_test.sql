-- 步骤3 验证用种子数据：往 retrade_test 灌 3000 行/表，制造选择性 + 时间分布。
-- 仅用于索引命中验证；验证后由配套脚本 TRUNCATE 还原，不影响集成测试回滚库。
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS=0;
SET SESSION cte_max_recursion_depth = 10000;

-- product: seller_id 1..50, status 0..6, category 1..10
INSERT INTO product (seller_id, category_id, title, condition_level, price, stock, status, seller_credit_snapshot, view_count, fav_count, created_at, updated_at)
SELECT 1+FLOOR(RAND()*50), 1+FLOOR(RAND()*10), CONCAT('商品',n), 1+FLOOR(RAND()*5),
       ROUND(RAND()*500,2), 1+FLOOR(RAND()*100), 1+FLOOR(RAND()*6), 50+FLOOR(RAND()*50),
       FLOOR(RAND()*2000), FLOOR(RAND()*80),
       NOW() - INTERVAL FLOOR(RAND()*1095) DAY - INTERVAL FLOOR(RAND()*86400) SECOND,
       NOW() - INTERVAL FLOOR(RAND()*1095) DAY
FROM (WITH RECURSIVE c(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM c WHERE n<3000) SELECT n FROM c) t;

-- review: order_id 唯一; product_id 1..3000; reviewer/reviewee 1..200; rating 1..5
INSERT INTO review (order_id, product_id, reviewer_id, reviewee_id, rating, created_at)
SELECT 9000000+n, 1+FLOOR(RAND()*3000), 1+FLOOR(RAND()*200), 1+FLOOR(RAND()*200), 1+FLOOR(RAND()*5),
       NOW() - INTERVAL FLOOR(RAND()*1095) DAY - INTERVAL FLOOR(RAND()*86400) SECOND
FROM (WITH RECURSIVE c(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM c WHERE n<3000) SELECT n FROM c) t;

-- notification: member_id 1..200, type 1..5, is_read 0/1
INSERT INTO notification (member_id, type, title, is_read, created_at)
SELECT 1+FLOOR(RAND()*200), 1+FLOOR(RAND()*5), CONCAT('通知',n), FLOOR(RAND()*2),
       NOW() - INTERVAL FLOOR(RAND()*1095) DAY - INTERVAL FLOOR(RAND()*86400) SECOND
FROM (WITH RECURSIVE c(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM c WHERE n<3000) SELECT n FROM c) t;

-- wallet_transactions: user_id 1..200, direction 1/2
INSERT INTO wallet_transactions (user_id, direction, amount, created_at)
SELECT 1+FLOOR(RAND()*200), 1+FLOOR(RAND()*2)+1, ROUND(RAND()*1000,2),
       NOW() - INTERVAL FLOOR(RAND()*1095) DAY - INTERVAL FLOOR(RAND()*86400) SECOND
FROM (WITH RECURSIVE c(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM c WHERE n<3000) SELECT n FROM c) t;

-- orders: order_no 唯一; buyer 1..200; seller 1..50; product 1..3000; status 0..6
INSERT INTO orders (order_no, buyer_id, seller_id, product_id, quantity, amount, status, address_snapshot, created_at)
SELECT CONCAT('NO',n), 1+FLOOR(RAND()*200), 1+FLOOR(RAND()*50), 1+FLOOR(RAND()*3000),
       1+FLOOR(RAND()*3)+1, ROUND(RAND()*500,2), 1+FLOOR(RAND()*6), '{}',
       NOW() - INTERVAL FLOOR(RAND()*1095) DAY - INTERVAL FLOOR(RAND()*86400) SECOND
FROM (WITH RECURSIVE c(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM c WHERE n<3000) SELECT n FROM c) t;

-- payment: payment_no 唯一; order_id 唯一(uk_order); user 1..200; status 0..5
INSERT INTO payment (payment_no, order_id, order_no, user_id, channel, amount, status, created_at)
SELECT CONCAT('PN',n), 8000000+n, CONCAT('ONO',n), 1+FLOOR(RAND()*200), 'sandbox',
       ROUND(RAND()*500,2), 1+FLOOR(RAND()*6),
       NOW() - INTERVAL FLOOR(RAND()*1095) DAY - INTERVAL FLOOR(RAND()*86400) SECOND
FROM (WITH RECURSIVE c(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM c WHERE n<3000) SELECT n FROM c) t;

-- after_sale: after_no 唯一; order_id 任意; user 1..200; type 1..2; status 0..4
INSERT INTO after_sale (after_no, order_id, user_id, type, reason, status, refund_amount, created_at)
SELECT CONCAT('AS',n), 7000000+n, 1+FLOOR(RAND()*200), 1+FLOOR(RAND()*2)+1, '质量问题',
       1+FLOOR(RAND()*5), ROUND(RAND()*300,2),
       NOW() - INTERVAL FLOOR(RAND()*1095) DAY - INTERVAL FLOOR(RAND()*86400) SECOND
FROM (WITH RECURSIVE c(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM c WHERE n<3000) SELECT n FROM c) t;

-- message: conversation_id 任意; sender/receiver 1..200; type 1..3; is_read 0/1
INSERT INTO message (conversation_id, sender_id, receiver_id, content, type, is_read, created_at)
SELECT 6000000+n, 1+FLOOR(RAND()*200), 1+FLOOR(RAND()*200), CONCAT('消息',n), 1+FLOOR(RAND()*3)+1,
       FLOOR(RAND()*2),
       NOW() - INTERVAL FLOOR(RAND()*1095) DAY - INTERVAL FLOOR(RAND()*86400) SECOND
FROM (WITH RECURSIVE c(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM c WHERE n<3000) SELECT n FROM c) t;

-- 刷新统计信息，让优化器基于真实分布选索引
ANALYZE TABLE review, notification, product, wallet_transactions, orders, payment, after_sale, message;
