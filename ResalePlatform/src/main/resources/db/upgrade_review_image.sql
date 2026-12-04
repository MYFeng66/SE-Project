-- =====================================================================
--  增量升级脚本：新增评价图片子表 review_image
--  用途：已有数据库（不想重建）时执行本脚本
--  执行：mysql -uroot -p resale_platform < upgrade_review_image.sql
--  说明：schema.sql 已同步包含该表；本脚本可重复执行（IF NOT EXISTS）
--        旧字段 review.images（逗号分隔）保留兼容，新数据建议写入本表
-- =====================================================================

SET NAMES utf8mb4;
USE `resale_platform`;

CREATE TABLE IF NOT EXISTS `review_image` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `review_id`   BIGINT UNSIGNED NOT NULL                COMMENT '评价 id',
  `url`         VARCHAR(255)    NOT NULL                COMMENT '图片地址',
  `sort_no`     INT             NOT NULL DEFAULT 0      COMMENT '排序，0 为首图',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_review_sort` (`review_id`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价图片表';
