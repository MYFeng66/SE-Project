/* ==========================================================
   order.js —— 订单列表 + 订单详情（真实接口）
   列表：GET /orders?view=buyer|seller
   详情：GET /orders/{orderNo}
   动作：POST /orders/{no}/pay|cancel|ship|receive|refund
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = {
    headTitle: $('headTitle'), back: $('back'),
    statusHead: $('statusHead'), sMain: $('sMain'), sSub: $('sSub'),
    goodsList: $('goodsList'), rName: $('rName'), rAddr: $('rAddr'),
    oNo: $('oNo'), oTime: $('oTime'), oAmount: $('oAmount'),
    actionFoot: $('actionFoot'), toast: $('toast'), mask: $('mask'), modal: $('modal'),
  };

  const STATUS_TEXT = {
    UNPAID: '待付款', PAID: '已付款 / 待发货', SHIPPED: '已发货', FINISHED: '已完成',
    TO_REVIEW: '待评价', REVIEWED: '已评价', CANCELLED: '已取消',
    REFUNDING: '退款中', REFUNDED: '已退款',
  };
  const TIP = {
    UNPAID: '请在订单有效期内完成付款',
    PAID: '已付款，等待卖家发货',
    SHIPPED: '卖家已发货，收到后请确认收货',
    FINISHED: '交易已完成，可评价卖家',
    REVIEWED: '交易已完成，感谢评价',
    REFUNDING: '退款处理中，卖家或客服会尽快响应',
    REFUNDED: '退款已完成',
    CANCELLED: '订单已取消，商品已恢复可售',
  };
  const HEAD_CLASS = {
    UNPAID: '', PAID: '', SHIPPED: '', FINISHED: 'done', TO_REVIEW: 'warn',
    REVIEWED: 'done', CANCELLED: 'off', REFUNDING: 'warn', REFUNDED: 'done',
  };

  const params = new URLSearchParams(location.search);
  let orderNo = params.get('no');
  let view = 'orders';            // orders | resv
  const seg = document.getElementById('seg');
  let detail = null;
  const scrollEl = document.querySelector('.scroll');

  function toast(msg, ms) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), ms || 2200);
  }
  function openModal(html) { el.modal.innerHTML = html; el.mask.classList.add('show'); }
  function closeModal() { el.mask.classList.remove('show'); }
  el.mask.addEventListener('click', (e) => { if (e.target === el.mask) closeModal(); });

  const fmt = (t) => (t || '').replace('T', ' ').slice(0, 16);

  function toLogin() {
    location.replace('login.html?next=' + encodeURIComponent('order.html'));
  }

  /* ==================== 我的预约 ==================== */
  const RESV_TEXT = { WAITING: '待确认', CONFIRMED: '已确认', CANCELLED: '已取消', CLOSED: '已关闭' };

  async function renderReservations() {
    el.headTitle.textContent = '我的预约';
    el.statusHead.style.display = 'none';
    el.actionFoot.innerHTML = '';

    const res = await api.myReservations();
    if (res.code !== 0) {
      scrollEl.innerHTML = `<div class="empty"><div class="ico">🗂️</div><p>${res.message}</p></div>`;
      if (seg) seg.style.display = '';
      return;
    }
    const list = res.data.list || [];
    if (!list.length) {
      scrollEl.innerHTML = `
        <div class="empty"><div class="ico">📮</div><p>还没有预约</p>
        <span>在商品详情页点击「我要预约」</span>
        <button class="btn" onclick="location.href='home.html'">去逛逛</button></div>`;
      if (seg) seg.style.display = '';
      return;
    }

    const rows = list.map((r) => `
      <div class="row-card">
        <div class="row-main">
          <div class="row-thumb">📮</div>
          <div class="row-info">
            <div class="row-title">${r.title || '商品 ' + r.productId}</div>
            <div class="row-sub">
              <span class="badge ${r.status === 'WAITING' ? 'orange' : r.status === 'CONFIRMED' ? 'green' : 'gray'}">${RESV_TEXT[r.status] || r.status}</span>
              <span>${r.createTime || ''}</span>
            </div>
            <div class="row-price">¥${r.price || '—'}</div>
          </div>
        </div>
        ${r.status === 'WAITING'
          ? `<div class="row-actions">
               <button class="btn-s" data-resv-cancel="${r.reservationId}">取消预约</button>
               <button class="btn-s primary" data-resv-open="${r.productId}">查看商品</button>
             </div>`
          : `<div class="row-actions">
               <button class="btn-s primary" data-resv-open="${r.productId}">查看商品</button>
             </div>`}
      </div>`).join('');

    const segHtml = seg ? seg.outerHTML : '';
    scrollEl.innerHTML = `<div class="list" style="padding-top:8px">${rows}</div>`;
    if (seg) seg.style.display = '';

    scrollEl.querySelectorAll('[data-resv-open]').forEach((n) => {
      n.addEventListener('click', () => (location.href = 'product.html?id=' + n.dataset.resvOpen));
    });
    scrollEl.querySelectorAll('[data-resv-cancel]').forEach((n) => {
      n.addEventListener('click', async () => {
        const res2 = await api.cancelReservation(n.dataset.resvCancel);
        if (res2.code !== 0) { toast(res2.message); return; }
        toast('已取消预约');
        await renderReservations();
      });
    });
  }

  /* ==================== 列表 ==================== */
  async function renderList() {
        el.headTitle.textContent = '我的订单';
    el.statusHead.style.display = 'none';
    el.actionFoot.innerHTML = '';

    const res = await api.listOrders(null, 'buyer');
    if (res.code !== 0) {
      scrollEl.innerHTML = `<div class="empty"><div class="ico">🗂️</div><p>${res.message}</p></div>`;
      return;
    }
    const list = res.data.list || [];
    if (!list.length) {
      scrollEl.innerHTML = `
        <div class="empty">
          <div class="ico">🧾</div>
          <p>还没有订单</p>
          <span>去首页看看有没有心仪的闲置</span>
          <button class="btn" onclick="location.href='home.html'">去逛逛</button>
        </div>`;
      return;
    }

    const rows = list.map((o) => `
      <div class="row-card" data-no="${o.orderNo}" style="cursor:pointer">
        <div class="row-main">
          <div class="row-thumb">${o.cover ? `<img src="${o.cover}" alt="">` : '📦'}</div>
          <div class="row-info">
            <div class="row-title">${o.title || '订单 ' + o.orderNo}</div>
            <div class="row-sub">
              <span class="badge ${o.status === 'UNPAID' ? 'orange' : o.status === 'CANCELLED' ? 'gray' : 'purple'}">${STATUS_TEXT[o.status] || o.status}</span>
              <span>${o.createTime || ''}</span>
            </div>
            <div class="row-price">¥${o.price}</div>
          </div>
        </div>
      </div>`).join('');

    scrollEl.innerHTML = `<div class="list" style="padding-top:8px">${rows}</div>`;
    scrollEl.querySelectorAll('.row-card').forEach((n) => {
      n.addEventListener('click', () => (location.href = 'order.html?no=' + n.dataset.no));
    });
  }

  /* ==================== 详情 ==================== */
  async function renderDetail() {
        el.headTitle.textContent = '订单详情';
    el.statusHead.style.display = '';

    const res = await api.getOrder(orderNo);
    if (res.code !== 0) {
      scrollEl.innerHTML = `
        <div class="empty"><div class="ico">🗂️</div><p>${res.message || '订单不存在'}</p>
        <button class="btn" onclick="location.href='order.html'">返回订单列表</button></div>`;
      el.actionFoot.innerHTML = '';
      return;
    }
    detail = res.data;
    const items = detail.items && detail.items.length ? detail.items : [];
    const first = items[0] || {};

    el.statusHead.className = 'status-head ' + (HEAD_CLASS[detail.status] || '');
    el.sMain.textContent = STATUS_TEXT[detail.status] || detail.status;
    el.sSub.textContent = TIP[detail.status] || '';

    el.goodsList.innerHTML = items.map((it) => `
      <div class="row-card" style="margin-bottom:8px">
        <div class="order-goods">
          <div class="row-thumb">${it.cover ? `<img src="${it.cover}" alt="">` : '📦'}</div>
          <div class="cart-info">
            <div class="row-title">${it.title}</div>
            <div class="row-sub"><span>×${it.quantity}</span></div>
          </div>
          <div class="row-price">¥${it.price}</div>
        </div>
      </div>`).join('') || `<div class="row-card"><div class="order-goods">
        <div class="row-thumb">📦</div><div class="cart-info">
        <div class="row-title">${first.title || '订单商品'}</div></div></div></div>`;

    el.rName.textContent = (detail.receiverName || '—') + ' · ' + (detail.receiverPhone || '—');
    el.rAddr.textContent = detail.receiverAddress || '—';
    el.oNo.textContent = detail.orderNo;
    el.oTime.textContent = fmt(detail.createTime);
    el.oAmount.textContent = '¥' + detail.totalAmount;

    renderActions(detail);
  }

  /* ==================== 操作栏 ==================== */
  function renderActions(o) {
    const acts = [];
    if (o.status === 'UNPAID') {
      acts.push({ k: 'cancel', t: '取消订单' });
      acts.push({ k: 'pay', t: '去支付', primary: true });
    } else if (o.status === 'PAID') {
      acts.push({ k: 'refund', t: '申请退款' });
      acts.push({ k: 'wait', t: '等待卖家发货', primary: true, disabled: true });
    } else if (o.status === 'SHIPPED') {
      acts.push({ k: 'refund', t: '申请退款' });
      acts.push({ k: 'receive', t: '确认收货', primary: true });
    } else if (o.status === 'FINISHED') {
      acts.push({ k: 'review', t: '去评价', primary: true });
    } else if (o.status === 'REFUNDING') {
      acts.push({ k: 'wait', t: '退款处理中', disabled: true });
    } else {
      acts.push({ k: 'wait', t: '订单已结束', disabled: true });
    }

    el.actionFoot.innerHTML = acts.map((a) => `
      <button class="btn${a.primary ? '' : ' btn-ghost'}" data-act="${a.k}"
        style="${a.primary ? 'margin-left:auto' : ''}" ${a.disabled ? 'disabled' : ''}>${a.t}</button>`).join('');
  }

  /* ==================== 支付 ==================== */
  function openPayModal() {
    openModal(`
      <h3>模拟支付</h3>
      <p>演示环境不接真实支付，请选择支付结果：</p>
      <div class="pay-options" id="payOpts">
        <div class="pay-opt on" data-r="SUCCESS"><span class="dot"></span>支付成功</div>
        <div class="pay-opt" data-r="FAIL"><span class="dot"></span>支付失败</div>
      </div>
      <div class="modal-foot">
        <button class="btn btn-ghost" id="mC">取消</button>
        <button class="btn" id="mOk">确认</button>
      </div>`);

    let result = 'SUCCESS';
    document.querySelectorAll('#payOpts .pay-opt').forEach((n) => {
      n.onclick = () => {
        result = n.dataset.r;
        document.querySelectorAll('#payOpts .pay-opt').forEach((x) => x.classList.toggle('on', x === n));
      };
    });
    $('mC').onclick = closeModal;
    $('mOk').onclick = async () => {
      closeModal();
      const requestId = 'req-' + Date.now() + '-' + Math.random().toString(16).slice(2, 8);
      const res = await api.payOrder(orderNo, result, requestId);
      if (res.code !== 0) {
        openModal(`<h3>支付失败</h3><p>${res.message}</p>
          <div class="modal-foot"><button class="btn" id="mRetry">重新支付</button></div>`);
        $('mRetry').onclick = () => { closeModal(); openPayModal(); };
        return;
      }
      toast('支付成功，已通知卖家发货');
      await renderDetail();
    };
  }

  /* ==================== 点击 ==================== */
  el.actionFoot.addEventListener('click', (e) => {
    const btn = e.target.closest('button[data-act]');
    if (!btn) return;
    const act = btn.dataset.act;

    if (act === 'pay') return openPayModal();

    if (act === 'review') {
      location.href = 'review.html?order=' + encodeURIComponent(orderNo);
      return;
    }

    if (act === 'receive') {
      openModal(`<h3>确认收货</h3><p>确认已收到商品且无误？确认后订单完成，可评价卖家。</p>
        <div class="modal-foot"><button class="btn btn-ghost" id="mC">再等等</button><button class="btn" id="mOk">确认收货</button></div>`);
      $('mC').onclick = closeModal;
      $('mOk').onclick = async () => {
        closeModal();
        const res = await api.receiveOrder(orderNo);
        if (res.code !== 0) { toast(res.message); return; }
        toast('已确认收货，订单完成');
        await renderDetail();
      };
      return;
    }

    if (act === 'refund') {
      const isShipped = detail && detail.status === 'SHIPPED';
      openModal(`
        <h3>申请退款</h3>
        <p>${isShipped ? '商品已发货：需先联系卖家退货，卖家收到货后退款。' : '商品未发货：卖家同意后全额退款；不同意则转客服处理。'}</p>
        <div class="addr-field"><label>退款原因</label>
          <textarea id="rfReason" rows="3" placeholder="请说明退款原因，便于卖家处理"></textarea></div>
        <div class="modal-foot" style="margin-top:16px">
          <button class="btn btn-ghost" id="mC">取消</button><button class="btn" id="mOk">提交申请</button>
        </div>`);
      $('mC').onclick = closeModal;
      $('mOk').onclick = async () => {
        const reason = $('rfReason').value.trim();
        if (!reason) { toast('请填写退款原因'); return; }
        const res = await api.applyRefund(orderNo, reason);
        if (res.code !== 0) { toast(res.message); return; }
        closeModal();
        toast('退款申请已提交，等待卖家处理');
        await renderDetail();
      };
      return;
    }

    if (act === 'cancel') {
      openModal(`<h3>取消订单</h3><p>取消后订单不可恢复，商品将恢复可售。</p>
        <div class="modal-foot"><button class="btn btn-ghost" id="mC">不取消</button><button class="btn" id="mOk">确认取消</button></div>`);
      $('mC').onclick = closeModal;
      $('mOk').onclick = async () => {
        closeModal();
        const res = await api.cancelOrder(orderNo, '买家取消');
        if (res.code !== 0) { toast(res.message); return; }
        toast('订单已取消');
        await renderDetail();
      };
    }
  });

  el.back.addEventListener('click', () => {
    if (orderNo) location.href = 'order.html';
    else history.length > 1 ? history.back() : (location.href = 'home.html');
  });

  /* ==================== 启动 ==================== */
  if (seg) {
    seg.addEventListener('click', (e) => {
      const b = e.target.closest('button[data-view]');
      if (!b) return;
      view = b.dataset.view;
      [...seg.children].forEach((x) => x.classList.toggle('active', x === b));
      if (view === 'resv') renderReservations();
      else renderList();
    });
  }

  if (orderNo) {
    if (seg) seg.style.display = 'none';
    renderDetail();
  } else {
    renderList();
  }
})();
