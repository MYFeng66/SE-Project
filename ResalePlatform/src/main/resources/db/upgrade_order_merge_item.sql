-- =====================================================================
--  订单并表升级（2026-12-10）：一商品一订单
--  快照字段（product_id / title_snapshot / cover_url）并入 order_info，
--  删除 order_item 表；total_amount 即成交价（一单一件）。
--  前置条件：order_info / order_item 中的订单数据已清空；
--            若库内还有订单数据，请先备份并按 order_item 回填快照再执行 DROP。
--  执行：mysql -uroot -p123456 --default-character-set=utf8mb4 resale_platform < upgrade_order_merge_item.sql
-- =====================================================================

USE `resale_platform`;

ALTER TABLE `order_info`
  MODIFY COLUMN `buyer_deleted`  TINYINT(1) NOT NULL DEFAULT 0 COMMENT '买家已删除（软删）',
  MODIFY COLUMN `seller_deleted` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '卖家已删除（软删）',
  ADD COLUMN `product_id`     BIGINT UNSIGNED NOT NULL              COMMENT '商品 id'          AFTER `seller_id`,
  ADD COLUMN `title_snapshot` VARCHAR(60)     NOT NULL              COMMENT '下单时标题快照'  AFTER `product_id`,
  ADD COLUMN `cover_url`      VARCHAR(255)             DEFAULT NULL COMMENT '下单时首图快照'  AFTER `title_snapshot`,
  ADD KEY `idx_product` (`product_id`);

DROP TABLE IF EXISTS `order_item`;
