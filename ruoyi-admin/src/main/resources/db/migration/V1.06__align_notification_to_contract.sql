-- M4 步骤3：对齐 notification 表与 retrade-common 契约(NotifyApi/NotificationVO)
-- 原 V1.00 的 user_id / type(VARCHAR) / ref_id 与契约(member_id / type tinyint 1-5 / ref_type / ref_id)不符，此处演进。
-- 开发库该表尚无业务数据，类型转换安全；若已有数据请先清空或备份。

ALTER TABLE `notification`
  CHANGE COLUMN `user_id` `member_id` BIGINT UNSIGNED NOT NULL COMMENT 'FK->member.id',
  CHANGE COLUMN `type` `type` TINYINT NOT NULL DEFAULT 1 COMMENT '1订单/2售后/3评价/4商品审核/5系统',
  ADD COLUMN `ref_type` VARCHAR(20) DEFAULT NULL COMMENT '关联业务类型(order/after_sale/review/product/admin)' AFTER `content`,
  MODIFY COLUMN `is_read` TINYINT NOT NULL DEFAULT 0 COMMENT '0未读/1已读';
