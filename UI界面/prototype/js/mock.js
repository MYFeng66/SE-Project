/* ==========================================================
   mock.js —— 假数据层
   路径与响应结构完全对齐《接口契约.md》，接后端时只需把
   mock.get / mock.post 换成 fetch，业务代码不用改。
   ========================================================== */
(function (global) {
  'use strict';

  const DB = {
    // 账号（演示用；真实实现由后端签发 token）
    users: [
      { phone: '13800000000', password: '123456', role: 'ADMIN',             nickname: '超级管理员', accountStatus: 'NORMAL' },
      { phone: '13800000001', password: '123456', role: 'CUSTOMER_SERVICE', nickname: '客服小美',   accountStatus: 'NORMAL' },
      { phone: '13800008888', password: '123456', role: 'USER',             nickname: '小何',       accountStatus: 'NORMAL' },
      { phone: '13800000003', password: '123456', role: 'USER',             nickname: '封禁用户',   accountStatus: 'BANNED' },
    ],
    // 邀请码（REQ-040）
    invites: { 'K7F2M9QX': { role: 'CUSTOMER_SERVICE', used: false } },
    // 验证码（REQ-003：直返，不真发短信）
    codes: {},
  };

  const REDIRECT = {
    USER: 'home.html',
    CUSTOMER_SERVICE: 'service.html',
    ADMIN: 'admin.html',
  };

  const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

  const api = {
    /** POST /api/auth/code */
    async sendCode(phone) {
      await sleep(300);
      const code = String(Math.floor(100000 + Math.random() * 900000));
      DB.codes[phone] = { code, expire: Date.now() + 300000, used: false };
      // 契约：{ code: 0, data: { code, expireSeconds } }
      return { code: 0, message: 'ok', data: { code, expireSeconds: 300 } };
    },

    /** POST /api/auth/login —— 密码或验证码二选一 */
    async login({ phone, password, code }) {
      await sleep(500);
      const user = DB.users.find((u) => u.phone === phone);
      if (!user) {
        return { code: 40100, message: '账号不存在，请先注册', data: null };
      }
      if (user.accountStatus === 'BANNED') {
        // REQ-028：封号不得进入任何界面
        return { code: 40102, message: '账号已被封禁，可提交申诉解封', data: null };
      }
      if (password !== undefined) {
        if (user.password !== password) {
          return { code: 40100, message: '手机号或密码不正确', data: null };
        }
      } else {
        const rec = DB.codes[phone];
        if (!rec || rec.used) return { code: 40100, message: '请先获取验证码', data: null };
        if (rec.expire < Date.now()) return { code: 40100, message: '验证码已过期，请重新获取', data: null };
        if (rec.code !== code) return { code: 40100, message: '验证码不正确', data: null };
        rec.used = true;
      }
      // 契约：{ token, role, redirect, nickname }
      return {
        code: 0,
        message: 'ok',
        data: {
          token: 'mock.' + btoa(JSON.stringify({ userId: phone, role: user.role })),
          role: user.role,
          nickname: user.nickname,
          redirect: REDIRECT[user.role],
        },
      };
    },

    /** POST /api/auth/register */
    async register({ phone, password, code, inviteCode }) {
      await sleep(500);
      if (DB.users.some((u) => u.phone === phone)) {
        return { code: 40001, message: '该手机号已注册', data: null };
      }
      let role = 'USER';
      if (inviteCode) {
        const inv = DB.invites[inviteCode];
        if (!inv || inv.used) return { code: 40041, message: '邀请码无效或已使用', data: null };
        inv.used = true;
        role = inv.role;
      }
      DB.users.push({ phone, password, role, nickname: '新用户', accountStatus: 'NORMAL' });
      return { code: 0, message: 'ok', data: { phone, role } };
    },
  };

  global.mock = api;
})(window);

/* ==========================================================
   商品数据（界面2/3/4/5 共用）
   ========================================================== */
(function (global) {
  const PRODUCTS = [
    { id: 1001, title: '高等数学 第七版 上下册 九成新', price: 28, category: 'TEXTBOOK',    status: 'PUBLISHED', seller: '小何', views: 320, emoji: '📘', g: '' },
    { id: 1002, title: '罗技 M590 静音无线鼠标 拆封未用', price: 89, category: 'ELECTRONICS', status: 'PUBLISHED', seller: '阿哲', views: 512, emoji: '🖱️', g: 'g2' },
    { id: 1003, title: '宿舍折叠小桌板 可床上使用',       price: 35, category: 'DAILY_GOODS', status: 'PUBLISHED', seller: '小林', views: 128, emoji: '🪑', g: 'g3' },
    { id: 1004, title: '捷安特 ATX 二手山地车 车况良好', price: 480, category: 'BIKE',       status: 'PUBLISHED', seller: '老陈', views: 890, emoji: '🚲', g: 'g4' },
    { id: 1005, title: '优衣库 摇粒绒外套 M 码 深灰',     price: 60, category: 'CLOTHING',   status: 'PUBLISHED', seller: '小周', views: 76,  emoji: '🧥', g: '' },
    { id: 1006, title: '羽毛球拍 双拍套装 附球三个',       price: 45, category: 'SPORTS',     status: 'PUBLISHED', seller: '小许', views: 210, emoji: '🏸', g: 'g2' },
    { id: 1007, title: '尤克里里 23 寸 学生入门款',       price: 150, category: 'INSTRUMENT', status: 'PUBLISHED', seller: '阿哲', views: 143, emoji: '🎸', g: 'g3' },
    { id: 1008, title: '台灯 + 收纳盒 打包出',           price: 20, category: 'OTHER',      status: 'SOLD_OUT',  seller: '小林', views: 95,  emoji: '💡', g: 'g4' },
    { id: 1009, title: '考研英语真题 2015-2025 全套',     price: 42, category: 'TEXTBOOK',   status: 'PUBLISHED', seller: '小何', views: 402, emoji: '📗', g: '' },
    { id: 1010, title: '机械键盘 87 键 茶轴 送键帽',      price: 199, category: 'ELECTRONICS', status: 'PUBLISHED', seller: '老陈', views: 731, emoji: '⌨️', g: 'g2' },
  ];

  const CATEGORY_TEXT = {
    TEXTBOOK: '教材教辅', ELECTRONICS: '电子设备', DAILY_GOODS: '生活用品', BIKE: '自行车与代步',
    CLOTHING: '衣物鞋帽', SPORTS: '运动器材', INSTRUMENT: '乐器', OTHER: '其他',
  };

  const api = global.mock || {};
  api.categories = CATEGORY_TEXT;
  api.products = PRODUCTS;

  /**
   * GET /api/products
   * @param {{keyword?:string, category?:string, status?:string, sort?:string, minPrice?:number, maxPrice?:number}} q
   */
  api.listProducts = function (q) {
    q = q || {};
    let list = PRODUCTS.slice();

    // 前台只展示已发布（含已售罄，用于演示禁用态）
    if (q.status) {
      list = list.filter((p) => p.status === q.status);
    } else {
      list = list.filter((p) => p.status === 'PUBLISHED' || p.status === 'SOLD_OUT');
    }
    if (q.category) list = list.filter((p) => p.category === q.category);
    if (q.keyword) {
      const k = q.keyword.trim();
      list = list.filter((p) => p.title.indexOf(k) >= 0 || (p.seller || '').indexOf(k) >= 0);
    }
    if (typeof q.minPrice === 'number' && !isNaN(q.minPrice)) list = list.filter((p) => p.price >= q.minPrice);
    if (typeof q.maxPrice === 'number' && !isNaN(q.maxPrice)) list = list.filter((p) => p.price <= q.maxPrice);

    switch (q.sort) {
      case 'HOT':        list.sort((a, b) => b.views - a.views); break;
      case 'PRICE_ASC':  list.sort((a, b) => a.price - b.price); break;
      case 'PRICE_DESC': list.sort((a, b) => b.price - a.price); break;
      default:           list.sort((a, b) => b.id - a.id);      // 最新（id 倒序近似）
    }
    return { code: 0, message: 'ok', data: { list, total: list.length } };
  };

  global.mock = api;
})(window);

/* ==========================================================
   界面3/5 用的商品详情与预约（模拟后端）
   ========================================================== */
(function (global) {
  const api = global.mock;

  // 追加两条不同状态的数据，用于演示"待审核 / 已下架"
  api.products.push(
    { id: 1011, title: '小米充电宝 20000mAh 全新未拆', price: 79, category: 'ELECTRONICS', status: 'PENDING', seller: '小何', views: 12, emoji: '🔋', g: 'g2' },
    { id: 1012, title: '台式机显示器 24 寸 1080P',      price: 260, category: 'ELECTRONICS', status: 'OFFLINE', seller: '小何', views: 98, emoji: '🖥️', g: 'g3' }
  );

  // 已预约记录（buyerId + productId 唯一，REQ-016）
  api.reservations = [];

  /** GET /api/products/{id} */
  api.getProduct = function (id) {
    const p = api.products.find((x) => String(x.id) === String(id));
    if (!p) return { code: 40402, message: '没有该商品', data: null };
    const reserved = api.reservations.some(
      (r) => r.productId === p.id && r.status !== 'CANCELLED'
    );
    return {
      code: 0, message: 'ok',
      data: Object.assign({}, p, {
        categoryText: api.categories[p.category],
        canBeReserved: p.status === 'PUBLISHED' && !reserved,
        reserved: reserved,
      }),
    };
  };

  /** POST /api/reservations */
  api.createReservation = function (productId) {
    const p = api.products.find((x) => String(x.id) === String(productId));
    if (!p) return { code: 40402, message: '没有该商品', data: null };
    if (p.status === 'SOLD_OUT') return { code: 40013, message: '该商品已售罄', data: null };
    if (p.status !== 'PUBLISHED') return { code: 40010, message: '该商品暂不可预约', data: null };

    const dup = api.reservations.some(
      (r) => String(r.productId) === String(productId) && r.status !== 'CANCELLED'
    );
    if (dup) return { code: 40901, message: '您已预约过该商品，请勿重复预约', data: null };

    api.reservations.push({ productId: p.id, status: 'WAITING', time: Date.now() });
    return { code: 0, message: 'ok', data: { status: 'WAITING' } };
  };

  /** POST /api/reports */
  api.report = function (targetType, targetId, reason) {
    if (!reason) return { code: 40061, message: '请选择举报理由', data: null };
    return { code: 0, message: 'ok', data: { reportId: Date.now() } };
  };
})(window);

/* ==========================================================
   界面4 商品发布与草稿（模拟后端）
   ========================================================== */
(function (global) {
  const api = global.mock;
  api.myProducts = [];

  /** POST /api/products （草稿） */
  api.saveProductDraft = function (data) {
    if (!data.title) return { code: 40011, message: '请填写商品标题', data: null };
    const id = Date.now();
    api.myProducts.push(Object.assign({ id, status: 'DRAFT', seller: '小何' }, data));
    return { code: 0, message: 'ok', data: { productId: id, status: 'DRAFT' } };
  };

  /** POST /api/products/{id}/submit */
  api.submitProduct = function (data) {
    // REQ-011：分类必选且单选
    if (!data.category) return { code: 40011, message: '请选择商品分类', data: null };
    if (!(data.price > 0)) return { code: 40012, message: '请输入正确的价格', data: null };
    const id = Date.now();
    api.myProducts.push(Object.assign({ id, status: 'PENDING', seller: '小何' }, data));
    return { code: 0, message: 'ok', data: { productId: id, status: 'PENDING' } };
  };
})(window);

/* ==========================================================
   界面5 我的商品与收到的预约（模拟后端）
   ========================================================== */
(function (global) {
  const api = global.mock;

  // 我的商品（卖家视角）：覆盖 5 种状态
  api.myProducts = [
    { id: 2001, title: '高等数学 第七版 上下册 九成新', price: 28,  category: 'TEXTBOOK',    status: 'PUBLISHED', views: 320, emoji: '📘', rejectReason: '' },
    { id: 2002, title: '考研英语真题 2015-2025 全套',   price: 42,  category: 'TEXTBOOK',    status: 'PENDING',   views: 0,   emoji: '📗', rejectReason: '' },
    { id: 2003, title: '台灯 + 收纳盒 打包出',         price: 20,  category: 'OTHER',       status: 'SOLD_OUT',  views: 95,  emoji: '💡', rejectReason: '' },
    { id: 2004, title: '尤克里里 23 寸 学生入门款',     price: 150, category: 'INSTRUMENT', status: 'OFFLINE',   views: 143, emoji: '🎸', rejectReason: '' },
    { id: 2005, title: '小米充电宝 20000mAh 全新未拆', price: 79,  category: 'ELECTRONICS', status: 'DRAFT',     views: 0,   emoji: '🔋', rejectReason: '' },
    { id: 2006, title: '四六级单词书（乱序版）',         price: 15,  category: 'TEXTBOOK',   status: 'DRAFT',     views: 0,   emoji: '📕', rejectReason: '封面图片不清晰，请重新拍摄并上传清晰图片后再次提交。' },
  ];

  // 收到的预约（卖家视角）
  api.reservationsReceived = [
    { id: 301, productId: 2001, productTitle: '高等数学 第七版 上下册 九成新', buyer: '小林', time: '10-26 09:12', status: 'WAITING' },
    { id: 302, productId: 2001, productTitle: '高等数学 第七版 上下册 九成新', buyer: '阿哲', time: '10-26 11:40', status: 'WAITING' },
    { id: 303, productId: 2003, productTitle: '台灯 + 收纳盒 打包出',           buyer: '小周', time: '10-25 18:05', status: 'CONFIRMED' },
  ];

  api.STATUS_TEXT = {
    DRAFT: '草稿', PENDING: '待审核', PUBLISHED: '已发布', SOLD_OUT: '已售罄', OFFLINE: '已下架',
  };

  /** GET /api/my/products?status= */
  api.listMyProducts = function (status) {
    const list = api.myProducts.filter((p) => !status || p.status === status);
    return { code: 0, message: 'ok', data: { list, total: list.length } };
  };

  /** POST /api/products/{id}/submit | soldout | offline | reonline */
  api.setProductStatus = function (id, action) {
    const p = api.myProducts.find((x) => String(x.id) === String(id));
    if (!p) return { code: 40402, message: '没有该商品', data: null };
    const MAP = {
      submit:   'PENDING',   soldout: 'SOLD_OUT',
      offline:  'OFFLINE',   reonline: 'PENDING',
    };
    p.status = MAP[action];
    if (action === 'submit' || action === 'reonline') p.rejectReason = '';
    return { code: 0, message: 'ok', data: { status: p.status } };
  };

  /** DELETE /api/products/{id} */
  api.deleteProduct = function (id) {
    const i = api.myProducts.findIndex((x) => String(x.id) === String(id));
    if (i < 0) return { code: 40402, message: '没有该商品', data: null };
    api.myProducts.splice(i, 1);
    return { code: 0, message: 'ok', data: null };
  };

  /** GET /api/reservations/received */
  api.listReceivedReservations = function () {
    return { code: 0, message: 'ok', data: { list: api.reservationsReceived.slice() } };
  };

  /** POST /api/reservations/{id}/confirm —— 生成未支付订单（REQ-017） */
  api.confirmReservation = function (id) {
    const r = api.reservationsReceived.find((x) => String(x.id) === String(id));
    if (!r) return { code: 40403, message: '预约不存在', data: null };
    if (r.status !== 'WAITING') return { code: 40904, message: '该预约已处理', data: null };
    r.status = 'CONFIRMED';
    const orderNo = 'O20261026' + String(Math.floor(Math.random() * 9000) + 1000);
    return { code: 0, message: 'ok', data: { reservationStatus: 'CONFIRMED', orderNo, orderStatus: 'UNPAID' } };
  };
})(window);

/* ==========================================================
   界面6~9 数据（模拟后端）
   ========================================================== */
(function (global) {
  const api = global.mock;

  /* ---------- 购物车 ---------- */
  api.cart = [
    { id: 501, productId: 1001, title: '高等数学 第七版 上下册 九成新', price: 28, emoji: '📘', qty: 1, seller: '小何', invalid: false },
    { id: 502, productId: 1006, title: '羽毛球拍 双拍套装 附球三个',     price: 45, emoji: '🏸', qty: 2, seller: '小许', invalid: false },
    { id: 503, productId: 1005, title: '优衣库 摇粒绒外套 M 码 深灰',     price: 60, emoji: '🧥', qty: 1, seller: '小周', invalid: true, invalidReason: '商品已下架' },
  ];

  /* ---------- 订单 ---------- */
  api.orders = [
    { orderNo: 'O20261026001', title: '机械键盘 87 键 茶轴 送键帽', price: 199, emoji: '⌨️', qty: 1, seller: '老陈',
      status: 'UNPAID', createTime: '2026-10-26 09:12', receiver: { name: '李同学', phone: '138****8888', address: '某大学东区 3 栋 201' },
      requestId: 'req-9001', cansell: false },
    { orderNo: 'O20261025008', title: '捷安特 ATX 二手山地车 车况良好', price: 480, emoji: '🚲', qty: 1, seller: '老陈',
      status: 'SHIPPED', createTime: '2026-10-25 15:40', deliverTime: '2026-10-26 10:00',
      receiver: { name: '李同学', phone: '138****8888', address: '某大学东区 3 栋 201' } },
    { orderNo: 'O20261022003', title: '尤克里里 23 寸 学生入门款', price: 150, emoji: '🎸', qty: 1, seller: '阿哲',
      status: 'FINISHED', createTime: '2026-10-22 11:00', finishTime: '2026-10-23 09:30',
      receiver: { name: '李同学', phone: '138****8888', address: '某大学东区 3 栋 201' } },
  ];

  api.ORDER_TEXT = {
    UNPAID: '待付款', PAID: '已付款 / 待发货', SHIPPED: '已发货', FINISHED: '已完成',
    TO_REVIEW: '待评价', REVIEWED: '已评价', CANCELLED: '已取消', REFUNDING: '退款中', REFUNDED: '已退款',
  };

  api.ORDER_TIP = {
    UNPAID: '请在订单有效期内完成付款，超时订单将自动取消',
    PAID: '已通知卖家发货，请耐心等待',
    SHIPPED: '卖家已发货，收到后请确认收货',
    FINISHED: '交易已完成，欢迎评价卖家',
    REFUNDING: '退款申请处理中，卖家或客服会尽快响应',
    REFUNDED: '退款已完成，金额原路返回',
    CANCELLED: '订单已取消，商品已恢复可售',
  };

  /** GET /api/orders */
  api.listOrders = function (status) {
    const list = api.orders.filter((o) => !status || o.status === status);
    return { code: 0, message: 'ok', data: { list, total: list.length } };
  };

  /** GET /api/orders/{no} */
  api.getOrder = function (no) {
    const o = api.orders.find((x) => x.orderNo === no);
    if (!o) return { code: 40404, message: '订单不存在', data: null };
    return { code: 0, message: 'ok', data: Object.assign({}, o, { statusText: api.ORDER_TEXT[o.status], tip: api.ORDER_TIP[o.status] }) };
  };

  /** POST /api/orders/{no}/pay  —— 幂等：同一 requestId 只成功一次（REQ-036） */
  api.payOrder = function (no, mockResult, requestId) {
    const o = api.orders.find((x) => x.orderNo === no);
    if (!o) return { code: 40404, message: '订单不存在', data: null };
    if (mockResult === 'FAIL') return { code: 40021, message: '支付失败，订单未生成', data: null };
    if (o.status !== 'UNPAID') {
      if (o.status === 'PAID') return { code: 0, message: '重复提交，已返回原结果', data: { status: 'PAID' } };
      return { code: 40902, message: '当前订单状态不允许支付', data: null };
    }
    o.status = 'PAID';
    o.requestId = requestId;
    return { code: 0, message: 'ok', data: { status: 'PAID' } };
  };

  /** POST /api/orders/{no}/receive */
  api.receiveOrder = function (no) {
    const o = api.orders.find((x) => x.orderNo === no);
    if (!o) return { code: 40404, message: '订单不存在', data: null };
    o.status = 'FINISHED';
    return { code: 0, message: 'ok', data: { status: 'FINISHED' } };
  };

  /** POST /api/orders/{no}/refund */
  api.applyRefund = function (no, reason) {
    const o = api.orders.find((x) => x.orderNo === no);
    if (!o) return { code: 40404, message: '订单不存在', data: null };
    if (!reason) return { code: 40061, message: '请填写退款原因', data: null };
    o.status = 'REFUNDING';
    o.refundReason = reason;
    return { code: 0, message: 'ok', data: { refundId: Date.now(), status: 'REFUNDING' } };
  };

  /* ---------- 评价 ---------- */
  api.reviews = [
    { id: 701, orderNo: 'O20261022003', product: '尤克里里 23 寸 学生入门款', buyer: '李同学',
      rating: 5, content: '琴很新，卖家还送了备用弦，面交很顺利，推荐！',
      time: '2026-10-23 10:20', images: ['🎸', '🎵'], appended: '用了两周，音色依然很稳。',
      reply: '谢谢支持，有问题随时找我～' },
  ];

  /** POST /api/reviews */
  api.createReview = function (d) {
    if (!d.rating) return { code: 40061, message: '请选择评分', data: null };
    if (!d.content) return { code: 40062, message: '请填写评价内容', data: null };
    const r = { id: Date.now(), orderNo: d.orderNo, product: '机械键盘 87 键 茶轴 送键帽', buyer: '李同学',
                rating: d.rating, content: d.content, time: '刚刚', images: [], appended: '', reply: '' };
    api.reviews.unshift(r);
    const o = api.orders.find((x) => x.orderNo === d.orderNo);
    if (o) o.status = 'REVIEWED';
    return { code: 0, message: 'ok', data: { reviewId: r.id } };
  };

  /* ---------- 后台 ---------- */
  api.adminStats = {
    pendingProducts: 12, rejected: 5, reportsHandled: 37, bannedUsers: 3, todayOrders: 128,
  };

  api.pendingProducts = [
    { id: 801, title: '小米充电宝 20000mAh 全新未拆', seller: '小何', price: 79, category: '电子设备', time: '10-26 09:20', emoji: '🔋' },
    { id: 802, title: '四六级单词书（乱序版）',       seller: '小林', price: 15, category: '教材教辅', time: '10-26 10:05', emoji: '📕' },
    { id: 803, title: '台灯 + 收纳盒 打包出',         seller: '阿哲', price: 20, category: '生活用品', time: '10-26 11:30', emoji: '💡' },
  ];

  api.tickets = [
    { id: 901, user: '小周', content: '买的衣服有破损，申请退款卖家不同意', status: '待处理', time: '10-26 10:12' },
    { id: 902, user: '小林', content: '商品被误封，想申诉解封',             status: '待处理', time: '10-26 09:30' },
  ];

  /** POST /api/admin/products/{id}/approve | reject */
  api.auditProduct = function (id, action, reason) {
    if (action === 'reject' && !reason) return { code: 40031, message: '驳回必须填写原因', data: null };
    const i = api.pendingProducts.findIndex((x) => String(x.id) === String(id));
    if (i >= 0) api.pendingProducts.splice(i, 1);
    return { code: 0, message: 'ok', data: { status: action === 'approve' ? 'PUBLISHED' : 'DRAFT' } };
  };
})(window);
