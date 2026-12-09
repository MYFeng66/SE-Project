-- =====================================================================
--  校园二手交易系统 · 建表脚本
--  数据库：MySQL 8.0+　引擎：InnoDB　字符集：utf8mb4
--  约定：主键自增 BIGINT UNSIGNED；金额 DECIMAL(10,2)；枚举存 VARCHAR；
--        不建外键约束（逻辑外键由服务层保证）；需要留痕的表加 deleted。
--  执行：mysql -uroot -p < schema.sql
--  说明：手机验证码存 Redis（resale:code:*），本脚本不建 verify_code 表。
-- =====================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE DATABASE IF NOT EXISTS `resale_platform`
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `resale_platform`;

-- ---------------------------------------------------------------------
-- M1 账号与权限
-- ---------------------------------------------------------------------

DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
  `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `phone`          VARCHAR(20)     NOT NULL                COMMENT '登录手机号',
  `password_hash`  VARCHAR(100)    NOT NULL                COMMENT '加盐哈希后的密码',
  `password_salt`  VARCHAR(32)              DEFAULT NULL   COMMENT '盐值（用 BCrypt 时可为空）',
  `nickname`       VARCHAR(30)     NOT NULL                COMMENT '昵称',
  `avatar_url`     VARCHAR(255)             DEFAULT NULL   COMMENT '头像地址',
  `role`           VARCHAR(20)     NOT NULL DEFAULT 'USER' COMMENT 'USER/CUSTOMER_SERVICE/ADMIN',
  `account_status` VARCHAR(20)     NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL/BANNED',
  `ban_reason`     VARCHAR(200)             DEFAULT NULL   COMMENT '封禁原因',
  `banned_at`      DATETIME                 DEFAULT NULL   COMMENT '封禁时间',
  `last_login_at`  DATETIME                 DEFAULT NULL   COMMENT '最近登录时间',
  `create_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_phone` (`phone`),
  KEY `idx_role` (`role`),
  KEY `idx_status` (`account_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表（买家/卖家/客服/管理员共用）';

DROP TABLE IF EXISTS `invite_code`;
CREATE TABLE `invite_code` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `code`        VARCHAR(16)     NOT NULL                COMMENT '邀请码',
  `role`        VARCHAR(20)     NOT NULL                COMMENT '可开通角色：CUSTOMER_SERVICE/ADMIN',
  `created_by`  BIGINT UNSIGNED NOT NULL                COMMENT '生成人 user.id',
  `used_by`     BIGINT UNSIGNED          DEFAULT NULL   COMMENT '使用人 user.id',
  `used`        TINYINT(1)      NOT NULL DEFAULT 0      COMMENT '是否已使用',
  `expire_time` DATETIME        NOT NULL                COMMENT '过期时间',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`),
  KEY `idx_role_used` (`role`, `used`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='特权账号邀请码表';

DROP TABLE IF EXISTS `appeal`;
CREATE TABLE `appeal` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`      BIGINT UNSIGNED NOT NULL                COMMENT '申诉人 user.id',
  `reason`       VARCHAR(500)    NOT NULL                COMMENT '申诉理由',
  `status`       VARCHAR(20)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/AGREED/REJECTED',
  `audit_result` VARCHAR(200)             DEFAULT NULL   COMMENT '管理员审核备注',
  `auditor_id`   BIGINT UNSIGNED          DEFAULT NULL   COMMENT '审核人 user.id',
  `audit_time`   DATETIME                 DEFAULT NULL   COMMENT '审核时间',
  `create_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='封禁申诉表';

-- ---------------------------------------------------------------------
-- M2 商品
-- ---------------------------------------------------------------------

DROP TABLE IF EXISTS `product`;
CREATE TABLE `product` (
  `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `seller_id`      BIGINT UNSIGNED NOT NULL                COMMENT '卖家 user.id',
  `title`          VARCHAR(60)     NOT NULL                COMMENT '标题',
  `description`    VARCHAR(2000)            DEFAULT NULL   COMMENT '描述',
  `price`          DECIMAL(10,2)   NOT NULL                COMMENT '价格，>= 0.01',
  `category`       VARCHAR(20)     NOT NULL                COMMENT 'TEXTBOOK/ELECTRONICS/DAILY_GOODS/BIKE/CLOTHING/SPORTS/INSTRUMENT/OTHER',
  `status`         VARCHAR(20)     NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/PENDING/PUBLISHED/SOLD_OUT/OFFLINE/DELETED',
  `reject_reason`  VARCHAR(200)             DEFAULT NULL   COMMENT '审核驳回原因',
  `view_count`     INT UNSIGNED    NOT NULL DEFAULT 0      COMMENT '浏览量，HOT 排序用',
  `submit_time`    DATETIME                 DEFAULT NULL   COMMENT '提交审核时间',
  `publish_time`   DATETIME                 DEFAULT NULL   COMMENT '审核通过时间',
  `deleted`        TINYINT(1)      NOT NULL DEFAULT 0      COMMENT '逻辑删除',
  `create_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_seller_status` (`seller_id`, `status`),
  KEY `idx_list` (`status`, `category`, `price`),
  KEY `idx_publish_time` (`publish_time`),
  KEY `idx_view` (`view_count`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

DROP TABLE IF EXISTS `product_image`;
CREATE TABLE `product_image` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `product_id`  BIGINT UNSIGNED NOT NULL                COMMENT '商品 id',
  `url`         VARCHAR(255)    NOT NULL                COMMENT '图片地址',
  `sort_no`     INT             NOT NULL DEFAULT 0      COMMENT '排序，0 为首图',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_product_sort` (`product_id`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品图片表';

DROP TABLE IF EXISTS `audit_record`;
CREATE TABLE `audit_record` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `product_id` BIGINT UNSIGNED NOT NULL                COMMENT '商品 id',
  `admin_id`   BIGINT UNSIGNED NOT NULL                COMMENT '审核人 user.id',
  `result`     VARCHAR(20)     NOT NULL                COMMENT 'APPROVED/REJECTED',
  `reason`     VARCHAR(200)             DEFAULT NULL   COMMENT '驳回时必填',
  `audit_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '审核时间',
  PRIMARY KEY (`id`),
  KEY `idx_product` (`product_id`),
  KEY `idx_admin_time` (`admin_id`, `audit_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品审核记录表';

DROP TABLE IF EXISTS `product_status_change`;
CREATE TABLE `product_status_change` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `product_id`    BIGINT UNSIGNED NOT NULL                COMMENT '商品 id',
  `from_status`   VARCHAR(20)              DEFAULT NULL   COMMENT '原状态，新建时为空',
  `to_status`     VARCHAR(20)     NOT NULL                COMMENT '目标状态',
  `operator_id`   BIGINT UNSIGNED          DEFAULT NULL   COMMENT '操作人，系统操作时为空',
  `operator_role` VARCHAR(20)              DEFAULT NULL   COMMENT '操作人角色',
  `remark`        VARCHAR(200)             DEFAULT NULL   COMMENT '备注',
  `change_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '变更时间',
  PRIMARY KEY (`id`),
  KEY `idx_product_time` (`product_id`, `change_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品状态流转记录表';

DROP TABLE IF EXISTS `favorite`;
CREATE TABLE `favorite` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`     BIGINT UNSIGNED NOT NULL                COMMENT '收藏人 user.id',
  `product_id`  BIGINT UNSIGNED NOT NULL                COMMENT '被收藏商品 id',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_product` (`user_id`, `product_id`),
  KEY `idx_user_time` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品收藏表';

DROP TABLE IF EXISTS `user_address`;
CREATE TABLE `user_address` (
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

-- ---------------------------------------------------------------------
-- M3 预约
-- ---------------------------------------------------------------------

DROP TABLE IF EXISTS `reservation`;
CREATE TABLE `reservation` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `product_id`   BIGINT UNSIGNED NOT NULL                COMMENT '商品 id',
  `buyer_id`     BIGINT UNSIGNED NOT NULL                COMMENT '买家 user.id',
  `status`       VARCHAR(20)     NOT NULL DEFAULT 'WAITING' COMMENT 'WAITING/CONFIRMED/CANCELLED/CLOSED',
  `active_flag`  TINYINT                  DEFAULT 1      COMMENT '生效标记，失效置 NULL 以释放唯一键',
  `remark`       VARCHAR(200)             DEFAULT NULL   COMMENT '备注',
  `cancel_by`    BIGINT UNSIGNED          DEFAULT NULL   COMMENT '取消人 user.id',
  `cancel_time`  DATETIME                 DEFAULT NULL   COMMENT '取消时间',
  `close_reason` VARCHAR(100)             DEFAULT NULL   COMMENT '下架/售罄导致关闭的原因',
  `order_id`     BIGINT UNSIGNED          DEFAULT NULL   COMMENT '确认后生成的订单 id',
  `create_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_buyer_active` (`product_id`, `buyer_id`, `active_flag`),
  KEY `idx_buyer_status` (`buyer_id`, `status`),
  KEY `idx_product_status` (`product_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预约表（同一商品同一买家只允许一条生效预约）';

-- ---------------------------------------------------------------------
-- M4 交易
-- ---------------------------------------------------------------------

DROP TABLE IF EXISTS `order_info`;
CREATE TABLE `order_info` (
  `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no`         VARCHAR(24)     NOT NULL                COMMENT '业务单号',
  `buyer_id`         BIGINT UNSIGNED NOT NULL                COMMENT '买家 user.id',
  `seller_id`        BIGINT UNSIGNED NOT NULL                COMMENT '卖家 user.id',
  `total_amount`     DECIMAL(10,2)   NOT NULL                COMMENT '订单总额',
  `status`           VARCHAR(20)     NOT NULL DEFAULT 'UNPAID' COMMENT 'UNPAID/PAID/SHIPPED/FINISHED/TO_REVIEW/REVIEWED/CANCELLED/REFUNDING/REFUNDED',
  `receiver_name`    VARCHAR(30)     NOT NULL                COMMENT '收货人',
  `receiver_phone`   VARCHAR(20)     NOT NULL                COMMENT '收货电话',
  `receiver_address` VARCHAR(200)    NOT NULL                COMMENT '收货地址',
  `request_id`       VARCHAR(64)              DEFAULT NULL   COMMENT '支付幂等 ID',
  `pay_time`         DATETIME                 DEFAULT NULL   COMMENT '支付时间',
  `ship_time`        DATETIME                 DEFAULT NULL   COMMENT '发货时间',
  `finish_time`      DATETIME                 DEFAULT NULL   COMMENT '完成时间',
  `cancel_time`      DATETIME                 DEFAULT NULL   COMMENT '取消时间',
  `cancel_reason`    VARCHAR(200)             DEFAULT NULL   COMMENT '取消原因',
  `create_time`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  UNIQUE KEY `uk_buyer_request` (`buyer_id`, `request_id`),
  KEY `idx_buyer_status` (`buyer_id`, `status`),
  KEY `idx_seller_status` (`seller_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表（uk_buyer_request 承担支付幂等）';

DROP TABLE IF EXISTS `order_item`;
CREATE TABLE `order_item` (
  `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id`       BIGINT UNSIGNED NOT NULL                COMMENT '订单 id',
  `product_id`     BIGINT UNSIGNED NOT NULL                COMMENT '商品 id',
  `title_snapshot` VARCHAR(60)     NOT NULL                COMMENT '下单时标题快照',
  `cover_url`      VARCHAR(255)             DEFAULT NULL   COMMENT '下单时首图快照',
  `price`          DECIMAL(10,2)   NOT NULL                COMMENT '成交单价',
  `quantity`       INT             NOT NULL DEFAULT 1      COMMENT '数量',
  `create_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_order` (`order_id`),
  KEY `idx_product` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细表（存下单时快照）';

DROP TABLE IF EXISTS `cart_item`;
CREATE TABLE `cart_item` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `buyer_id`    BIGINT UNSIGNED NOT NULL                COMMENT '买家 user.id',
  `product_id`  BIGINT UNSIGNED NOT NULL                COMMENT '商品 id',
  `quantity`    INT             NOT NULL DEFAULT 1      COMMENT '数量',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_buyer_product` (`buyer_id`, `product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车表';

DROP TABLE IF EXISTS `payment`;
CREATE TABLE `payment` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id`    BIGINT UNSIGNED NOT NULL                COMMENT '订单 id',
  `pay_no`      VARCHAR(32)     NOT NULL                COMMENT '支付流水号',
  `amount`      DECIMAL(10,2)   NOT NULL                COMMENT '支付金额',
  `result`      VARCHAR(20)     NOT NULL                COMMENT 'SUCCESS/FAIL',
  `fail_reason` VARCHAR(100)             DEFAULT NULL   COMMENT '失败原因',
  `pay_time`    DATETIME                 DEFAULT NULL   COMMENT '支付成功时间',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order` (`order_id`),
  UNIQUE KEY `uk_pay_no` (`pay_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付记录表（模拟支付）';

DROP TABLE IF EXISTS `refund_request`;
CREATE TABLE `refund_request` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id`      BIGINT UNSIGNED NOT NULL                COMMENT '订单 id',
  `buyer_id`      BIGINT UNSIGNED NOT NULL                COMMENT '申请人 user.id',
  `reason`        VARCHAR(300)    NOT NULL                COMMENT '退款理由',
  `stage`         VARCHAR(20)     NOT NULL DEFAULT 'SELLER' COMMENT 'SELLER/SERVICE/ADMIN',
  `seller_agree`  TINYINT(1)               DEFAULT NULL   COMMENT 'NULL 未处理，1 同意，0 拒绝',
  `handler_id`    BIGINT UNSIGNED          DEFAULT NULL   COMMENT '处理人 user.id',
  `handle_result` VARCHAR(100)             DEFAULT NULL   COMMENT '处理结论',
  `ticket_id`     BIGINT UNSIGNED          DEFAULT NULL   COMMENT '转客服后生成的工单 id',
  `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `handle_time`   DATETIME                 DEFAULT NULL   COMMENT '处理时间',
  PRIMARY KEY (`id`),
  KEY `idx_order` (`order_id`),
  KEY `idx_stage` (`stage`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退款申请表';

-- ---------------------------------------------------------------------
-- M5 评价
-- ---------------------------------------------------------------------

DROP TABLE IF EXISTS `review`;
CREATE TABLE `review` (
  `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id`       BIGINT UNSIGNED NOT NULL                COMMENT '订单 id，一单一评',
  `buyer_id`       BIGINT UNSIGNED NOT NULL                COMMENT '评价人 user.id',
  `seller_id`      BIGINT UNSIGNED NOT NULL                COMMENT '被评卖家 user.id',
  `rating`         TINYINT UNSIGNED NOT NULL               COMMENT '1~5 星',
  `content`        VARCHAR(500)    NOT NULL                COMMENT '评价内容',
  `images`         VARCHAR(500)             DEFAULT NULL   COMMENT '图片地址，逗号分隔',
  `append_content` VARCHAR(500)             DEFAULT NULL   COMMENT '追评内容',
  `append_time`    DATETIME                 DEFAULT NULL   COMMENT '追评时间',
  `deleted`        TINYINT(1)      NOT NULL DEFAULT 0      COMMENT '逻辑删除',
  `create_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order` (`order_id`),
  KEY `idx_seller` (`seller_id`),
  KEY `idx_rating` (`rating`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价表';

DROP TABLE IF EXISTS `review_reply`;
CREATE TABLE `review_reply` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `review_id`   BIGINT UNSIGNED NOT NULL                COMMENT '被回评价 id',
  `seller_id`   BIGINT UNSIGNED NOT NULL                COMMENT '卖家 user.id',
  `content`     VARCHAR(300)    NOT NULL                COMMENT '回评内容',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_review` (`review_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卖家回评表';

DROP TABLE IF EXISTS `review_image`;
CREATE TABLE `review_image` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `review_id`   BIGINT UNSIGNED NOT NULL                COMMENT '评价 id',
  `url`         VARCHAR(255)    NOT NULL                COMMENT '图片地址',
  `sort_no`     INT             NOT NULL DEFAULT 0      COMMENT '排序，0 为首图',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_review_sort` (`review_id`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价图片表';

-- ---------------------------------------------------------------------
-- M6 治理
-- ---------------------------------------------------------------------

DROP TABLE IF EXISTS `report`;
CREATE TABLE `report` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `reporter_id`   BIGINT UNSIGNED NOT NULL                COMMENT '举报人 user.id',
  `target_type`   VARCHAR(20)     NOT NULL                COMMENT 'PRODUCT/USER',
  `target_id`     BIGINT UNSIGNED NOT NULL                COMMENT '被举报对象 id',
  `reason`        VARCHAR(300)    NOT NULL                COMMENT '举报理由',
  `status`        VARCHAR(20)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/HANDLED/REJECTED',
  `handle_result` VARCHAR(200)             DEFAULT NULL   COMMENT '处理结论',
  `handler_id`    BIGINT UNSIGNED          DEFAULT NULL   COMMENT '处理人 user.id',
  `handle_time`   DATETIME                 DEFAULT NULL   COMMENT '处理时间',
  `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`),
  KEY `idx_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='举报表';

DROP TABLE IF EXISTS `ticket`;
CREATE TABLE `ticket` (
  `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`          BIGINT UNSIGNED NOT NULL                COMMENT '发起人 user.id',
  `source`           VARCHAR(20)     NOT NULL DEFAULT 'USER' COMMENT 'USER/REFUND/SYSTEM',
  `order_no`         VARCHAR(24)              DEFAULT NULL   COMMENT '关联订单号',
  `title`            VARCHAR(60)     NOT NULL                COMMENT '工单标题',
  `status`           VARCHAR(20)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PROCESSING/DONE',
  `handler_id`       BIGINT UNSIGNED          DEFAULT NULL   COMMENT '受理客服 user.id',
  `forward_to_admin` TINYINT(1)      NOT NULL DEFAULT 0      COMMENT '是否已转派管理员',
  `forward_remark`   VARCHAR(200)             DEFAULT NULL   COMMENT '转派说明',
  `create_time`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`),
  KEY `idx_handler` (`handler_id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客服工单表';

DROP TABLE IF EXISTS `ticket_message`;
CREATE TABLE `ticket_message` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `ticket_id`   BIGINT UNSIGNED NOT NULL                COMMENT '所属工单 id',
  `sender_id`   BIGINT UNSIGNED NOT NULL                COMMENT '发送人 user.id',
  `sender_role` VARCHAR(20)     NOT NULL                COMMENT 'USER/CUSTOMER_SERVICE/ADMIN/SYSTEM',
  `content`     VARCHAR(1000)   NOT NULL                COMMENT '消息内容',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_ticket_time` (`ticket_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工单对话消息表';

-- 买家 ↔ 卖家私聊；用户 ↔ 客服的会话复用上方 ticket / ticket_message
DROP TABLE IF EXISTS `chat_conversation`;
CREATE TABLE `chat_conversation` (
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

DROP TABLE IF EXISTS `chat_message`;
CREATE TABLE `chat_message` (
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

-- ---------------------------------------------------------------------
-- M7 支撑
-- ---------------------------------------------------------------------

DROP TABLE IF EXISTS `notification`;
CREATE TABLE `notification` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `receiver_id` BIGINT UNSIGNED NOT NULL                COMMENT '接收人 user.id',
  `type`        VARCHAR(20)     NOT NULL                COMMENT 'RESERVATION/ORDER/AUDIT/REPORT/SYSTEM',
  `title`       VARCHAR(60)     NOT NULL                COMMENT '标题',
  `content`     VARCHAR(300)    NOT NULL                COMMENT '正文',
  `ref_type`    VARCHAR(20)              DEFAULT NULL   COMMENT '关联对象类型',
  `ref_id`      BIGINT UNSIGNED          DEFAULT NULL   COMMENT '关联对象 id',
  `read_flag`   TINYINT(1)      NOT NULL DEFAULT 0      COMMENT '已读标记',
  `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_receiver_read` (`receiver_id`, `read_flag`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内通知表';

DROP TABLE IF EXISTS `operation_log`;
CREATE TABLE `operation_log` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `operator_id`   BIGINT UNSIGNED NOT NULL                COMMENT '操作人 user.id',
  `operator_role` VARCHAR(20)     NOT NULL                COMMENT '操作时角色',
  `operate_type`  VARCHAR(40)     NOT NULL                COMMENT '如 PRODUCT_OFFLINE、USER_BAN',
  `target_type`   VARCHAR(20)              DEFAULT NULL   COMMENT '目标类型',
  `target_id`     BIGINT UNSIGNED          DEFAULT NULL   COMMENT '目标 id',
  `result`        VARCHAR(20)     NOT NULL DEFAULT 'SUCCESS' COMMENT 'SUCCESS/FAIL',
  `remark`        VARCHAR(200)             DEFAULT NULL   COMMENT '备注',
  `ip`            VARCHAR(45)              DEFAULT NULL   COMMENT '操作 IP',
  `operate_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_operator_time` (`operator_id`, `operate_time`),
  KEY `idx_type` (`operate_type`),
  KEY `idx_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

SET FOREIGN_KEY_CHECKS = 1;

-- =====================================================================
--  可选：初始化演示账号（密码均为 123456）
--  注意：下面 password_hash 是 BCrypt 对 "123456" 的常见哈希，
--        若登录失败请用后端注册接口重新生成，不要直接依赖此值。
-- =====================================================================
-- INSERT INTO `user` (`phone`,`password_hash`,`nickname`,`role`) VALUES
--   ('13800008888', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '李同学', 'USER'),
--   ('13800008889', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '王同学', 'USER'),
--   ('13800000001', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '客服小南', 'CUSTOMER_SERVICE'),
--   ('13800000000', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '管理员', 'ADMIN');
