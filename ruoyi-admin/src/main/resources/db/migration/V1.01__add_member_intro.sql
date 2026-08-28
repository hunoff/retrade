-- M1 步骤4：member 表补充个人简介字段（P0 接口契约 GET/PATCH /users/me 需要 intro）
ALTER TABLE member ADD COLUMN `intro` VARCHAR(200) DEFAULT NULL COMMENT '个人简介' AFTER `avatar`;
