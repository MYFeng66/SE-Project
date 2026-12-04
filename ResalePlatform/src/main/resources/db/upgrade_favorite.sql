-- =====================================================================
--  增量升级脚本：新增商品收藏表 favorite
--  用途：已有数据库（不想重建）时执行本脚本
--  执行：mysql -uroot -p resale_platform < upgrade_favorite.sql
--  说明：schema.sql 已同步包含该表；本脚本可重复执行（IF NOT EXISTS）
-- =====================================================================

SET NAMES utf8mb4;
USE `resale_platform`;

CREATE TABLE IF NOT EXISTS `favorite` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`     BIGINT UNSIGNED NOT NULL                COMMENT '收藏人 user.id',
  `product_id`  BIGINT UNSIGNED NOT NULL                COMMENT '被收藏商品 id',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_product` (`user_id`, `product_id`),
  KEY `idx_user_time` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品收藏表';
