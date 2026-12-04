-- =====================================================================
--  增量脚本：私聊会话与消息表（可重复执行）
--  用途：买家 ↔ 卖家私聊；用户 ↔ 客服复用 ticket / ticket_message，不建新表
--  执行：mysql -uroot -p resale_platform < upgrade_chat.sql
-- =====================================================================

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `chat_conversation` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `buyer_id`     BIGINT UNSIGNED NOT NULL                COMMENT '买家 user.id',
  `seller_id`    BIGINT UNSIGNED NOT NULL                COMMENT '卖家 user.id',
  `product_id`   BIGINT UNSIGNED NOT NULL                COMMENT '关联商品 id',
  `last_message` VARCHAR(255)             DEFAULT NULL   COMMENT '最后一条消息（冗余，列表页展示）',
  `last_time`    DATETIME                 DEFAULT NULL   COMMENT '最后消息时间（列表页排序）',
  `create_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_buyer_seller_product` (`buyer_id`, `seller_id`, `product_id`),
  KEY `idx_buyer_time` (`buyer_id`, `last_time`),
  KEY `idx_seller_time` (`seller_id`, `last_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='买家-卖家私聊会话表';

CREATE TABLE IF NOT EXISTS `chat_message` (
  `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `conversation_id` BIGINT UNSIGNED NOT NULL                COMMENT '所属会话 chat_conversation.id',
  `sender_id`       BIGINT UNSIGNED NOT NULL                COMMENT '发送人 user.id',
  `receiver_id`     BIGINT UNSIGNED NOT NULL                COMMENT '接收人 user.id',
  `content`         VARCHAR(1000)   NOT NULL                COMMENT '消息内容',
  `is_read`         TINYINT(1)      NOT NULL DEFAULT 0      COMMENT '接收人是否已读',
  `create_time`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
  PRIMARY KEY (`id`),
  KEY `idx_conv_time` (`conversation_id`, `create_time`),
  KEY `idx_receiver_read` (`receiver_id`, `is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='私聊消息表';
