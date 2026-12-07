-- =====================================================================
--  演示数据（开发/答辩用）
--  执行：mysql -uroot -p123456 --default-character-set=utf8mb4 < data.sql
--  注意：会清空 resale_platform 下所有表的数据，再插入固定 id 的样本
--  密码统一 123456，哈希规则见 PasswordUtils：md5(密码 + "resale")
-- =====================================================================

USE `resale_platform`;
SET FOREIGN_KEY_CHECKS = 0;

TRUNCATE TABLE `user`;
TRUNCATE TABLE `invite_code`;
TRUNCATE TABLE `appeal`;
TRUNCATE TABLE `product`;
TRUNCATE TABLE `product_image`;
TRUNCATE TABLE `audit_record`;
TRUNCATE TABLE `product_status_change`;
TRUNCATE TABLE `reservation`;
TRUNCATE TABLE `order_info`;
TRUNCATE TABLE `order_item`;
TRUNCATE TABLE `cart_item`;
TRUNCATE TABLE `payment`;
TRUNCATE TABLE `refund_request`;
TRUNCATE TABLE `review`;
TRUNCATE TABLE `review_reply`;
TRUNCATE TABLE `favorite`;
TRUNCATE TABLE `report`;
TRUNCATE TABLE `ticket`;
TRUNCATE TABLE `ticket_message`;
TRUNCATE TABLE `notification`;
TRUNCATE TABLE `operation_log`;

SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
-- 用户：id 固定，方便前端演示；密码均为 123456
-- 头像为项目内置占位图，实际文件在 ResalePlatform/Pics/IconPics/mock/
-- ---------------------------------------------------------------------
INSERT INTO `user` (`id`, `phone`, `password_hash`, `nickname`, `avatar_url`, `role`, `account_status`, `ban_reason`) VALUES
  (1, '13800008888', '1155cc43b816ee3f142eb6c5967cd7ae', '李同学',     '/images/avatar/mock/li.jpg',     'USER',             'NORMAL', NULL),
  (2, '13800008889', '1155cc43b816ee3f142eb6c5967cd7ae', '王同学',     '/images/avatar/mock/wang.jpg',   'USER',             'NORMAL', NULL),
  (3, '13800008890', '1155cc43b816ee3f142eb6c5967cd7ae', '陈同学',     '/images/avatar/mock/chen.jpg',   'USER',             'NORMAL', NULL),
  (4, '13800000001', '1155cc43b816ee3f142eb6c5967cd7ae', '客服小南',   '/images/avatar/mock/cs.jpg',     'CUSTOMER_SERVICE', 'NORMAL', NULL),
  (5, '13800000000', '1155cc43b816ee3f142eb6c5967cd7ae', '超级管理员', '/images/avatar/mock/admin.jpg',  'ADMIN',            'NORMAL', NULL),
  (6, '13800000003', '1155cc43b816ee3f142eb6c5967cd7ae', '封禁用户',   NULL,                             'USER',             'BANNED', '发布违规商品');

-- ---------------------------------------------------------------------
-- 邀请码：一个可用、一个已用
-- ---------------------------------------------------------------------
INSERT INTO `invite_code` (`code`, `role`, `created_by`, `used_by`, `used`, `expire_time`) VALUES
  ('K7F2M9QX', 'CUSTOMER_SERVICE', 5, NULL, 0, DATE_ADD(NOW(), INTERVAL 7 DAY)),
  ('ADM2026OK', 'ADMIN',           5, NULL, 0, DATE_ADD(NOW(), INTERVAL 3 DAY));

-- ---------------------------------------------------------------------
-- 商品：8 已发布 + 1 待审核 + 1 草稿（带驳回原因）+ 1 已售罄 + 1 已下架
-- seller：1=李同学 2=王同学 3=陈同学
-- ---------------------------------------------------------------------
INSERT INTO `product` (`id`, `seller_id`, `title`, `description`, `price`, `category`, `status`, `reject_reason`, `view_count`, `publish_time`, `submit_time`) VALUES
  (101, 2, '高等数学 第七版 上下册 九成新', '无笔记，书角轻微磨损，适合大一新生', 28.00, 'TEXTBOOK',    'PUBLISHED', NULL, 320, NOW(), NOW()),
  (102, 2, '罗技 M590 静音无线鼠标 拆封未用', '送礼闲置，包装完整，可当面验货',     89.00, 'ELECTRONICS', 'PUBLISHED', NULL, 512, NOW(), NOW()),
  (103, 3, '宿舍折叠小桌板 可床上使用',       '承重 20kg，宿舍搬走清仓',             35.00, 'DAILY_GOODS', 'PUBLISHED', NULL, 128, NOW(), NOW()),
  (104, 3, '捷安特 ATX 二手山地车 车况良好',   '骑行两年，刹车链条刚保养',           480.00, 'BIKE',        'PUBLISHED', NULL, 890, NOW(), NOW()),
  (105, 3, '优衣库 摇粒绒外套 M 码 深灰',      '穿过两次，无异味，可试穿',            60.00, 'CLOTHING',    'PUBLISHED', NULL,  76, NOW(), NOW()),
  (106, 2, '羽毛球拍 双拍套装 附球三个',       '碳素拍，线还很紧',                    45.00, 'SPORTS',      'PUBLISHED', NULL, 210, NOW(), NOW()),
  (107, 3, '尤克里里 23 寸 学生入门款',        '附琴包与备用弦，音准正常',           150.00, 'INSTRUMENT',  'PUBLISHED', NULL, 143, NOW(), NOW()),
  (108, 1, '考研英语真题 2015-2025 全套',      '只做过前三年，其余全新',              42.00, 'TEXTBOOK',    'PUBLISHED', NULL, 402, NOW(), NOW()),
  (109, 2, '小米充电宝 20000mAh 全新未拆',     '双十一多买的，未拆封',                79.00, 'ELECTRONICS', 'PENDING',   NULL,  12, NULL,  NOW()),
  (110, 1, '四六级单词书（乱序版）',            '有少量标注',                          15.00, 'TEXTBOOK',    'DRAFT',     '封面图片不清晰，请重新拍摄后提交', 0, NULL, NULL),
  (111, 3, '台灯 + 收纳盒 打包出',             '台灯三档调光，收纳盒九成新',          20.00, 'OTHER',       'SOLD_OUT',  NULL,  95, NOW(), NOW()),
  (112, 2, '台式机显示器 24 寸 1080P',         '有轻微亮点，介意勿拍',               260.00, 'ELECTRONICS', 'OFFLINE',   NULL,  98, NOW(), NOW());

-- 商品封面：每件商品一张内置占位图，实际文件在 ResalePlatform/Pics/ProductPics/mock/
INSERT INTO `product_image` (`product_id`, `url`, `sort_no`) VALUES
  (101, '/images/product/mock/p101.jpg', 0),
  (102, '/images/product/mock/p102.jpg', 0),
  (103, '/images/product/mock/p103.jpg', 0),
  (104, '/images/product/mock/p104.jpg', 0),
  (105, '/images/product/mock/p105.jpg', 0),
  (106, '/images/product/mock/p106.jpg', 0),
  (107, '/images/product/mock/p107.jpg', 0),
  (108, '/images/product/mock/p108.jpg', 0),
  (109, '/images/product/mock/p109.jpg', 0),
  (110, '/images/product/mock/p110.jpg', 0),
  (111, '/images/product/mock/p111.jpg', 0),
  (112, '/images/product/mock/p112.jpg', 0);

-- 审核记录与状态流转（让后台日志页有数据）
INSERT INTO `audit_record` (`product_id`, `admin_id`, `result`, `reason`) VALUES
  (101, 5, 'APPROVED', NULL),
  (102, 5, 'APPROVED', NULL),
  (110, 5, 'REJECTED', '封面图片不清晰，请重新拍摄后提交');

INSERT INTO `product_status_change` (`product_id`, `from_status`, `to_status`, `operator_id`, `operator_role`, `remark`) VALUES
  (101, NULL,        'DRAFT',     2, 'USER',  '创建商品'),
  (101, 'DRAFT',     'PENDING',   2, 'USER',  '提交审核'),
  (101, 'PENDING',   'PUBLISHED', 5, 'ADMIN', '审核通过'),
  (110, 'PENDING',   'DRAFT',     5, 'ADMIN', '驳回：封面图片不清晰'),
  (111, 'PUBLISHED', 'SOLD_OUT',  3, 'USER',  '卖家标记售罄'),
  (112, 'PUBLISHED', 'OFFLINE',   2, 'USER',  '卖家下架');

-- ---------------------------------------------------------------------
-- 预约：买家 1 预约了 101 / 106；103 已被确认并生成订单
-- ---------------------------------------------------------------------
INSERT INTO `reservation` (`id`, `product_id`, `buyer_id`, `status`, `active_flag`, `create_time`) VALUES
  (201, 101, 1, 'WAITING',   1, DATE_SUB(NOW(), INTERVAL 2 HOUR)),
  (202, 106, 1, 'WAITING',   1, DATE_SUB(NOW(), INTERVAL 1 HOUR)),
  (203, 103, 1, 'CONFIRMED', 1, DATE_SUB(NOW(), INTERVAL 1 DAY));

-- ---------------------------------------------------------------------
-- 订单：待付款 / 已付款待发货 / 已发货 / 已完成
-- ---------------------------------------------------------------------
INSERT INTO `order_info` (`id`, `order_no`, `buyer_id`, `seller_id`, `total_amount`, `status`,
                          `receiver_name`, `receiver_phone`, `receiver_address`,
                          `pay_time`, `ship_time`, `finish_time`, `create_time`) VALUES
  (301, 'O202611290001', 1, 2, 199.00, 'UNPAID',  '李同学', '13800008888', '某大学东区 3 栋 201', NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 30 MINUTE)),
  (302, 'O202611280002', 1, 3, 150.00, 'PAID',    '李同学', '13800008888', '某大学东区 3 栋 201', DATE_SUB(NOW(), INTERVAL 2 DAY), NULL, NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),
  (303, 'O202611270003', 1, 3, 480.00, 'SHIPPED', '李同学', '13800008888', '某大学东区 3 栋 201', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), NULL, DATE_SUB(NOW(), INTERVAL 3 DAY)),
  (304, 'O202611260004', 1, 3, 60.00,  'FINISHED','李同学', '13800008888', '某大学东区 3 栋 201', DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY)),
  (305, 'O202611250005', 2, 1, 42.00,  'REVIEWED','王同学', '13800008889', '某大学东区 5 栋 108', DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY));

INSERT INTO `order_item` (`order_id`, `product_id`, `title_snapshot`, `price`, `quantity`) VALUES
  (301, 107, '尤克里里 23 寸 学生入门款',       150.00, 1),
  (302, 107, '尤克里里 23 寸 学生入门款',       150.00, 1),
  (303, 104, '捷安特 ATX 二手山地车 车况良好',  480.00, 1),
  (304, 105, '优衣库 摇粒绒外套 M 码 深灰',      60.00, 1),
  (305, 108, '考研英语真题 2015-2025 全套',      42.00, 1);

UPDATE `reservation` SET `order_id` = 302 WHERE `id` = 203;

-- 支付记录
INSERT INTO `payment` (`order_id`, `pay_no`, `amount`, `result`, `pay_time`) VALUES
  (302, 'P202611280002', 150.00, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 2 DAY)),
  (303, 'P202611270003', 480.00, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 3 DAY)),
  (304, 'P202611260004',  60.00, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 4 DAY)),
  (305, 'P202611250005',  42.00, 'SUCCESS', DATE_SUB(NOW(), INTERVAL 5 DAY));

-- 购物车（买家 1）
INSERT INTO `cart_item` (`buyer_id`, `product_id`, `quantity`) VALUES
  (1, 101, 1),
  (1, 106, 1),
  (1, 105, 1);

-- 收藏（买家 1）
INSERT INTO `favorite` (`user_id`, `product_id`) VALUES
  (1, 102),
  (1, 106),
  (1, 108);

-- 退款申请（订单 302 已申请，等待卖家处理）
INSERT INTO `refund_request` (`order_id`, `buyer_id`, `reason`, `stage`, `create_time`) VALUES
  (302, 1, '收到后发现琴颈有裂痕，与描述不符', 'SELLER', DATE_SUB(NOW(), INTERVAL 6 HOUR));
UPDATE `order_info` SET `status` = 'REFUNDING' WHERE `id` = 302;

-- ---------------------------------------------------------------------
-- 评价与回评
-- ---------------------------------------------------------------------
INSERT INTO `review` (`id`, `order_id`, `buyer_id`, `seller_id`, `rating`, `content`, `append_content`, `images`, `create_time`) VALUES
  (401, 304, 1, 3, 5, '外套很新，卖家面交很准时，推荐！', '穿了两周依旧很好，值这个价。', '/images/product/mock/p105.jpg', DATE_SUB(NOW(), INTERVAL 3 DAY)),
  (402, 305, 2, 1, 4, '真题挺全的，就是有几页有笔记。', NULL, '/images/product/mock/p108.jpg', DATE_SUB(NOW(), INTERVAL 4 DAY));

INSERT INTO `review_reply` (`review_id`, `seller_id`, `content`) VALUES
  (401, 3, '谢谢支持，有问题随时找我～');

-- ---------------------------------------------------------------------
-- 治理：举报、工单与对话
-- ---------------------------------------------------------------------
INSERT INTO `report` (`reporter_id`, `target_type`, `target_id`, `reason`, `status`) VALUES
  (1, 'PRODUCT', 112, '商品描述与实际不符，疑似虚假宣传', 'PENDING'),
  (2, 'USER',    6,   '该用户多次发布违禁品',             'HANDLED');

INSERT INTO `ticket` (`id`, `user_id`, `source`, `order_no`, `title`, `status`, `handler_id`) VALUES
  (501, 1, 'REFUND', 'O202611280002', '退款争议：尤克里里琴颈有裂痕', 'PENDING', NULL),
  (502, 2, 'USER',   NULL,             '账号被误封，申请解封',         'PROCESSING', 4);

INSERT INTO `ticket_message` (`ticket_id`, `sender_id`, `sender_role`, `content`) VALUES
  (501, 1, 'USER',             '卖家拒绝退款，希望客服介入'),
  (502, 2, 'USER',             '我没有发布违禁品，请核实'),
  (502, 4, 'CUSTOMER_SERVICE', '已收到，正在核对您的商品记录');

-- 封禁申诉
INSERT INTO `appeal` (`user_id`, `reason`, `status`) VALUES
  (6, '我只是卖了几本旧教材，不知道违反了哪条规则，希望管理员核实后解封。', 'PENDING');

-- 通知
INSERT INTO `notification` (`receiver_id`, `type`, `title`, `content`, `ref_type`, `ref_id`, `read_flag`) VALUES
  (1, 'RESERVATION', '预约成功', '你已预约「高等数学 第七版 上下册 九成新」，等待卖家确认', 'PRODUCT', 101, 0),
  (1, 'ORDER',       '订单待付款', '订单 O202611290001 待付款，请及时支付',                  'ORDER',   301, 0),
  (2, 'AUDIT',       '商品审核中', '「小米充电宝 20000mAh 全新未拆」已提交审核',              'PRODUCT', 109, 1);

-- 操作日志
INSERT INTO `operation_log` (`operator_id`, `operator_role`, `operate_type`, `target_type`, `target_id`, `result`, `remark`) VALUES
  (5, 'ADMIN', 'PRODUCT_APPROVE', 'PRODUCT', 101, 'SUCCESS', '审核通过'),
  (5, 'ADMIN', 'PRODUCT_REJECT',  'PRODUCT', 110, 'SUCCESS', '驳回：封面图片不清晰'),
  (5, 'ADMIN', 'USER_BAN',        'USER',      6, 'SUCCESS', '发布违规商品');
