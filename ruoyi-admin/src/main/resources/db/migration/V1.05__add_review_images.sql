-- M4 步骤2：评价图片列（步骤1 设计的 ReviewApi/ReviewVO 含 images，V1.00 的 review 表缺该列）
ALTER TABLE `review`
  ADD COLUMN `images` VARCHAR(1500) DEFAULT NULL COMMENT '评价图片URL(JSON数组,最多9张)'
  AFTER `tags`;
