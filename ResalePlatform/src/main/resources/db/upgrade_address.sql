-- =====================================================================
--  增量升级脚本：新增收货地址簿表 user_address
--  用途：已有数据库（不想重建）时执行本脚本
--  执行：mysql -uroot -p resale_platform < upgrade_address.sql
--  说明：schema.sql 已同步包含该表；本脚本可重复执行（IF NOT EXISTS）
-- =====================================================================

SET NAMES utf8mb4;
USE `resale_platform`;

CREATE TABLE IF NOT EXISTS `user_address` (
  `address_id`       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`          BIGINT UNSIGNED NOT NULL                COMMENT '所属用户 user.id',
  `receiver_name`    VARCHAR(32)     NOT NULL                COMMENT '收货人姓名',
  `receiver_phone`   VARCHAR(20)     NOT NULL                COMMENT '收货人手机号',
  `receiver_address` VARCHAR(200)    NOT NULL                COMMENT '完整收货地址（地区 + 详细地址）',
  `is_default`       TINYINT(1)      NOT NULL DEFAULT 0      COMMENT '是否默认地址：1 是 / 0 否',
  `create_time`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`address_id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收货地址簿';
