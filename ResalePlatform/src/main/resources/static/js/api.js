/* ==========================================================
   api.js —— 真实接口层
   浏览器 → nginx :80 → /api/* 剥掉前缀 → Spring Boot :8080
   统一返回 { code, message, data }：code === 0 表示成功
   ========================================================== */
(function (global) {
  'use strict';

  const BASE = '/api';

  function token() {
    return localStorage.getItem('token') || '';
  }

  function setSession(d) {
    if (d && d.token) localStorage.setItem('token', d.token);
    if (d && d.role) localStorage.setItem('role', d.role);
    if (d && d.nickname) localStorage.setItem('nickname', d.nickname);
  }

  function clearSession() {
    ['token', 'role', 'nickname'].forEach((k) => localStorage.removeItem(k));
  }

  async function request(method, path, body, extraHeaders) {
    const headers = Object.assign({ 'Content-Type': 'application/json' }, extraHeaders || {});
    const t = token();
    if (t) headers.Authorization = 'Bearer ' + t;

    let res;
    try {
      res = await fetch(BASE + path, {
        method,
        headers,
        body: body === undefined || body === null ? undefined : JSON.stringify(body),
      });
    } catch (e) {
      return { code: -1, message: '网络异常，请确认后端已启动', data: null };
    }

    if (res.status === 401) {
      clearSession();
    }

    let json = null;
    try {
      json = await res.json();
    } catch (e) {
      return { code: res.status, message: '服务返回异常（HTTP ' + res.status + '）', data: null };
    }

    // 登录态失效：清 token 并回登录页（不再静默失败）
    if (json && json.success === false && typeof json.errMessage === 'string'
        && /请先登录|登录已过期|登录凭证无效|无权访问/.test(json.errMessage)) {
      clearSession();
      if (!/login\.html/.test(location.pathname)) {
        const back = location.pathname.replace(/^\//, '') + location.search;
        location.replace('/login.html?next=' + encodeURIComponent(back));
      }
    }

    // 后端统一体：{ success, errMessage, data, total }
    if (json && typeof json.success === 'boolean') {
      return {
        code: json.success ? 0 : res.status === 200 ? 400 : res.status,
        message: json.success ? 'ok' : json.errMessage || '请求失败',
        data: json.data,
        total: json.total === undefined ? null : json.total,
      };
    }
    return { code: 500, message: '响应格式不正确', data: null };
  }

  const get = (p) => request('GET', p);
  const post = (p, b) => request('POST', p, b === undefined ? {} : b);
  const put = (p, b) => request('PUT', p, b === undefined ? {} : b);
  const del = (p, b) => request('DELETE', p, b);
  // 过滤空值与非有限数字（页面初始的 NaN 会污染查询串）
  const qs = (o) => {
    const parts = [];
    Object.keys(o || {}).forEach((k) => {
      const v = o[k];
      if (v === undefined || v === null || v === '') return;
      if (typeof v === 'number' && !Number.isFinite(v)) return;
      if (typeof v === 'string' && (v === 'NaN' || v === 'undefined')) return;
      parts.push(encodeURIComponent(k) + '=' + encodeURIComponent(v));
    });
    return parts.length ? '?' + parts.join('&') : '';
  };

  /* ---------- 展示文案（非数据，前端固定） ---------- */
  const api = {
    ORDER_TEXT: {
      UNPAID: '待付款', PAID: '已付款 / 待发货', SHIPPED: '已发货', FINISHED: '已完成',
      TO_REVIEW: '待评价', REVIEWED: '已评价', CANCELLED: '已取消',
      REFUNDING: '退款中', REFUNDED: '已退款',
    },
    ORDER_TIP: {
      UNPAID: '请在订单有效期内完成付款，超时订单将自动取消',
      PAID: '已通知卖家发货，请耐心等待',
      SHIPPED: '卖家已发货，收到后请确认收货',
      FINISHED: '交易已完成，欢迎评价卖家',
      REFUNDING: '退款申请处理中，卖家或客服会尽快响应',
      REFUNDED: '退款已完成，金额原路返回',
      CANCELLED: '订单已取消，商品已恢复可售',
    },
    STATUS_TEXT: {
      DRAFT: '草稿', PENDING: '待审核', PUBLISHED: '已发布',
      SOLD_OUT: '已售罄', OFFLINE: '已下架', DELETED: '已删除',
    },
    categories: {
      TEXTBOOK: '教材教辅', ELECTRONICS: '电子设备', DAILY_GOODS: '生活用品',
      BIKE: '自行车与代步', CLOTHING: '衣物鞋帽', SPORTS: '运动器材',
      INSTRUMENT: '乐器', OTHER: '其他',
    },
    session: { token, clear: clearSession },
  };

  /* ---------- 登录注册 ---------- */
  api.sendCode = (phone) => post('/auth/code?phone=' + encodeURIComponent(phone));

  api.register = (form) => post('/auth/register', form);

  api.login = async (form) => {
    const r = await post('/auth/login', form);
    if (r.code === 0) setSession(r.data);
    return r;
  };

  api.logout = async () => {
    const r = await post('/auth/logout');
    clearSession();
    return r;
  };

  api.me = () => get('/auth/me');

  // 公开的用户资料（卖家主页等），契约：GET /users/{id} → { userId, nickname, avatarUrl }
  api.getUser = (id) => get('/users/' + encodeURIComponent(id));

  // 修改个人资料，契约：POST /auth/profile { nickname, avatarUrl }
  api.updateProfile = (data) => post('/auth/profile', data);

  /* ---------- 收货地址簿 ----------
     契约：GET /addresses → data: [{addressId, receiverName, receiverPhone, receiverAddress, isDefault}]
           POST /addresses / PUT /addresses/{id} 同字段；POST /addresses/{id}/default 设默认
  ---------- */
  api.addresses = () => get('/addresses');

  api.createAddress = (data) => post('/addresses', data);

  api.updateAddress = (id, data) => put('/addresses/' + id, data);

  api.deleteAddress = (id) => del('/addresses/' + id);

  api.setDefaultAddress = (id) => post('/addresses/' + id + '/default');

  // 图片/头像上传，契约：POST /upload/image?type=product|avatar|review（multipart）→ data.url
  api.uploadImage = async (file, type) => {
    const fd = new FormData();
    fd.append('file', file);
    let raw;
    try {
      raw = await fetch(BASE + '/upload/image' + (type ? '?type=' + encodeURIComponent(type) : ''), {
        method: 'POST',
        headers: token() ? { Authorization: 'Bearer ' + token() } : {},
        body: fd,
      });
    } catch (e) {
      return { code: -1, message: '网络异常，上传失败', data: null };
    }
    let json = null;
    try { json = await raw.json(); } catch (e) { /* ignore */ }
    if (!raw.ok || !json || !json.success) {
      const msg = (json && json.errMessage) || ('上传失败（HTTP ' + raw.status + '）');
      return { code: raw.status || -1, message: msg, data: null };
    }
    return { code: 0, message: 'ok', data: json.data };
  };

  /* ---------- 收藏（后端接口）
     后端契约：
       GET  /products/favorite        → data: [{productId,title,price,category,cover,viewCount,status}]
       POST /products/favorite/{id}   → 添加/取消收藏统一入口（后端按当前状态切换）
  ---------- */
  const favCard = (p) => ({
    id: p.productId, title: p.title, price: p.price, category: p.category,
    categoryText: api.categories[p.category] || '其他',
    cover: p.cover, views: p.viewCount || 0, status: p.status || 'PUBLISHED',
    createTime: p.createTime,
  });

  api.fav = {
    _ids: null,      // Set<string>：已收藏商品 id（页面渲染爱心时同步读取）
    _loading: null,
    // 预加载已收藏 id 集合；未登录时静默为空集合，不请求后端
    load() {
      if (!token()) { this._ids = new Set(); return Promise.resolve(this._ids); }
      if (this._ids) return Promise.resolve(this._ids);
      if (this._loading) return this._loading;
      this._loading = (async () => {
        const r = await get('/products/favorite');
        const ids = new Set();
        if (r.code === 0) (r.data || []).forEach((p) => ids.add(String(p.productId)));
        this._ids = ids;
        this._loading = null;
        return ids;
      })();
      return this._loading;
    },
    has(id) { return !!(this._ids && this._ids.has(String(id))); },
    async list() {
      const r = await get('/products/favorite');
      if (r.code !== 0) return r;
      return { code: 0, message: 'ok', data: (r.data || []).map(favCard) };
    },
    // 添加与取消统一走 POST，后端切换后由 data 返回操作结果（true=已收藏）
    async toggle(id) {
      const key = String(id);
      const r = await post('/products/favorite/' + key);
      let on = null;
      if (r.code === 0) {
        on = r.data === true;
        this._ids = this._ids || new Set();
        if (on) this._ids.add(key); else this._ids.delete(key);
      }
      return { code: r.code, message: r.message, on };
    },
    // 收藏列表页的「取消收藏」：列表来自后端，当前必然已收藏，统一 POST 即取消
    async remove(id) {
      return this.toggle(id);
    },
  };

  /* ---------- 商品 ---------- */
  api.listProducts = async (q) => {
    q = q || {};
    // 卖家主页走独立路径，避免与首页 GET /products 的映射冲突
    const path = q.sellerId
      ? '/products/seller/' + encodeURIComponent(q.sellerId)
      : '/products';
    const r = await get(path + qs({
      keyword: q.keyword, category: q.category, minPrice: q.minPrice, maxPrice: q.maxPrice,
      sort: q.sort, page: q.page, size: q.size,
    }));
    if (r.code !== 0) return r;
    const list = (r.data || []).map((p) => ({
      id: p.productId, title: p.title, price: p.price, category: p.category,
      categoryText: api.categories[p.category] || '其他',
      cover: p.cover, views: p.viewCount || 0, status: p.status || 'PUBLISHED',
      seller: p.sellerNickname || '',
    }));
    return { code: 0, message: 'ok', data: { list, total: r.total } };
  };

  api.getProduct = async (id) => {
    const r = await get('/products/' + id);
    if (r.code !== 0) return r;
    const p = r.data;
    return {
      code: 0, message: 'ok',
      data: {
        id: p.id, title: p.title, price: p.price, description: p.description,
        category: p.category, categoryText: api.categories[p.category],
        cover: p.cover, images: p.images || [], views: p.viewCount || 0,
        status: p.status, canBeReserved: p.canBeReserved, seller: p.sellerNickname,
        sellerId: p.sellerId, sellerAvatar: p.sellerAvatarUrl || null,
        rejectReason: p.rejectReason || '',
      },
    };
  };

  api.createReservation = (productId) => post('/reservations', { productId });

  api.report = (targetType, targetId, reason) => post('/reports', { targetType, targetId, reason });

  api.saveProductDraft = (data) => post('/products/release', data);

  // 先创建（草稿）再提交审核
  api.submitProduct = async (data) => {
    const created = await post('/products/release', data);
    if (created.code !== 0) return created;
    const id = created.data.productId;
    const submitted = await post('/products/' + id + '/submit');
    if (submitted.code !== 0) return submitted;
    return { code: 0, message: 'ok', data: { productId: id, status: 'PENDING' } };
  };

  api.updateProduct = (id, data) => put('/products/' + id, data);

  api.myProducts = (status) => get('/products/mine' + qs({ status }));

  api.listMyProducts = (status) => api.myProducts(status);

  api.setProductStatus = (id, action) => post('/products/' + id + '/' + action);

  api.deleteProduct = (id) => del('/products/' + id);

  /* ---------- 预约 ---------- */
  api.listReceivedReservations = async () => {
    const r = await get('/reservations/received');
    if (r.code !== 0) return r;
    const list = (r.data || []).map((x) => ({
      id: x.reservationId,
      productId: x.productId,
      productTitle: x.title,
      buyer: x.buyerNickname,
      time: (x.createTime || '').replace('T', ' ').slice(0, 16),
      status: x.status,
    }));
    return { code: 0, message: 'ok', data: { list } };
  };

  api.listMyReservations = (status) => get('/reservations/mine' + qs({ status }));

  api.confirmReservation = (id) => post('/reservations/' + id + '/confirm');

  api.rejectReservation = (id, reason) => post('/reservations/' + id + '/reject', { reason });

  api.cancelReservation = (id) => del('/reservations/' + id);

  /* ---------- 购物车 ---------- */
  api.listCart = () => get('/cart');

  api.addCart = (productId, quantity) => post('/cart', { productId, quantity: quantity || 1 });

  api.updateCart = (id, quantity) => put('/cart/' + id, { quantity });

  api.removeCart = (id) => del('/cart/' + id);

  /* ---------- 订单 ---------- */
  api.listOrders = async (status, view) => {
    const r = await get('/orders' + qs({ status, view: view || 'buyer' }));
    if (r.code !== 0) return r;
    const list = (r.data || []).map((o) => ({
      orderNo: o.orderNo,
      title: o.title,
      price: o.totalAmount,
      cover: o.cover,
      status: o.status,
      createTime: (o.createTime || '').replace('T', ' ').slice(0, 16),
    }));
    return { code: 0, message: 'ok', data: { list, total: r.total } };
  };

  api.createOrder = (payload) => post('/orders', payload);

  api.deleteOrder = (no) => del('/orders/' + no);

  api.myReservations = async (status) => {
    const r = await get('/reservations/mine' + qs({ status }));
    if (r.code !== 0) return r;
    const list = (r.data || []).map((x) => ({
      reservationId: x.reservationId,
      productId: x.productId,
      title: x.title,
      price: x.price,
      status: x.status,
      createTime: (x.createTime || '').replace('T', ' ').slice(0, 16),
      orderId: x.orderId,
      closeReason: x.closeReason,
    }));
    return { code: 0, message: 'ok', data: { list } };
  };

  api.productReviews = (page, size) => get('/reviews' + qs({ page, size }));
  api.getOrder = (no) => get('/orders/' + no);

  api.payOrder = (no, mockResult, requestId) =>
    request('POST', '/orders/' + no + '/pay', { mockResult }, { 'X-Request-Id': requestId });

  api.cancelOrder = (no, reason) => post('/orders/' + no + '/cancel', { reason });

  api.shipOrder = (no) => post('/orders/' + no + '/ship');

  api.receiveOrder = (no) => post('/orders/' + no + '/receive');

  api.applyRefund = (no, reason) => post('/orders/' + no + '/refund', { reason });

  api.agreeRefund = (id) => post('/refunds/' + id + '/agree');

  api.rejectRefund = (id) => post('/refunds/' + id + '/reject');

  /* ---------- 评价 ---------- */
  api.listReviews = (sellerId) => get('/reviews' + qs({ sellerId }));

  api.createReview = (d) => post('/reviews', d);

  api.appendReview = (id, content) => post('/reviews/' + id + '/append', { content });

  api.replyReview = (id, content) => post('/reviews/' + id + '/reply', { content });

  api.deleteReview = (id) => del('/reviews/' + id);

  /* ---------- 消息 ---------- */
  // 会话列表（卖家私聊 + 客服会话）：GET /messages/conversations
  api.listConversations = () => get('/messages/conversations');

  // 创建或获取与对方的会话：receiverId = 对方用户 id（发送方由登录态推断），同一对用户复用同一会话
  api.openConversation = (receiverId) => post('/messages/conversations' + qs({ receiverId }));

  // 会话历史消息：游标增量（size=最近一页 / afterId=新消息 / beforeId=更早一页）
  api.conversationMessages = (conversationId, opts) =>
    get('/messages/conversations/' + encodeURIComponent(conversationId) + '/messages' + qs(opts || {}));

  api.sendConversationMessage = (conversationId, content) =>
    post('/messages/conversations/' + encodeURIComponent(conversationId) + '/messages', { content });

  // 标记会话已读：进入会话、轮询拉到新消息时调用；后端把接收者为当前用户的消息置为已读
  api.markConversationRead = (conversationId) =>
    post('/messages/conversations/' + encodeURIComponent(conversationId) + '/read');

  // 客服会话：获取/创建、历史消息、发送
  api.openCsConversation = () => post('/messages/cs');

  api.csMessages = (opts) => get('/messages/cs/messages' + qs(opts || {}));

  api.sendCsMessage = (content) => post('/messages/cs/messages', { content });

  /* ---------- 管理端 / 客服 ---------- */
  api.adminStats = async () => {
    const r = await get('/admin/stats');
    if (r.code !== 0) return r;
    return { code: 0, message: 'ok', data: r.data };
  };

  api.pendingProducts = async (status) => {
    const r = await get('/admin/products' + qs({ status: status || 'PENDING' }));
    if (r.code !== 0) return r;
    const list = (r.data || []).map((p) => ({
      id: p.productId, title: p.title, price: p.price,
      seller: p.sellerNickname, time: p.submitTime, category: p.category,
      cover: p.cover, images: p.images || [],
    }));
    return { code: 0, message: 'ok', data: { list } };
  };

  api.auditProduct = (id, action, reason) =>
    action === 'approve'
      ? post('/admin/products/' + id + '/approve')
      : post('/admin/products/' + id + '/reject', { reason });

  api.adminOfflineProduct = (id) => post('/admin/products/' + id + '/offline');

  api.adminUsers = (keyword, role) => get('/admin/users' + qs({ keyword, role }));

  api.banUser = (id, reason) => post('/admin/users/' + id + '/ban', { reason });

  api.unbanUser = (id) => post('/admin/users/' + id + '/unban');

  api.appeals = (status) => get('/admin/appeals' + qs({ status }));

  api.auditAppeal = (id, agree, remark) => post('/admin/appeals/' + id + '/audit', { agree, remark });

  api.invites = () => get('/admin/invites');

  api.createInvite = (role, expireHours) => post('/admin/invites', { role, expireHours });

  api.adminReports = (status) => get('/admin/reports' + qs({ status }));

  api.handleReport = (id, result) => post('/admin/reports/' + id + '/handle', { result });

  api.rejectReport = (id, remark) => post('/admin/reports/' + id + '/reject', { remark });

  api.adminLogs = (type) => get('/admin/logs' + qs({ type }));

  api.tickets = async (status) => {
    const r = await get('/cs/tickets' + qs({ status }));
    if (r.code !== 0) return r;
    const list = (r.data || []).map((t) => ({
      id: t.ticketId, user: t.userId, content: t.title,
      status: t.status === 'PENDING' ? '待处理' : t.status === 'PROCESSING' ? '处理中' : '已处理',
      orderNo: t.orderNo || null,
      time: (t.createTime || '').replace('T', ' ').slice(0, 16),
    }));
    return { code: 0, message: 'ok', data: { list } };
  };

  api.replyTicket = (id, content) => post('/cs/tickets/' + id + '/reply', { content });

  api.forwardTicket = (id, remark) => post('/cs/tickets/' + id + '/forward', { remark });

  api.sellerStats = () => get('/stats/seller');

  global.api = api;
})(window);
