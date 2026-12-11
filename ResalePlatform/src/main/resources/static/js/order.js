/* ==========================================================
   order.js —— 我的交易：我买到的 / 我卖出的 + 订单详情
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
  const STATUS_TEXT_SELLER = {
    UNPAID: '待买家付款', PAID: '待发货', SHIPPED: '已发货', FINISHED: '已完成',
    TO_REVIEW: '已完成', REVIEWED: '已完成', CANCELLED: '已取消',
    REFUNDING: '买家退款中', REFUNDED: '已退款',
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
  const TIP_SELLER = {
    UNPAID: '等待买家完成付款',
    PAID: '买家已付款，请尽快发货',
    SHIPPED: '已发货，等待买家确认收货',
    FINISHED: '交易完成，感谢你的服务',
    REVIEWED: '交易完成，感谢你的服务',
    REFUNDING: '买家申请退款，请尽快处理',
    REFUNDED: '退款已完成',
    CANCELLED: '订单已取消，商品已恢复可售',
  };
  const HEAD_CLASS = {
    UNPAID: '', PAID: '', SHIPPED: '', FINISHED: 'done', TO_REVIEW: 'warn',
    REVIEWED: 'done', CANCELLED: 'off', REFUNDING: 'warn', REFUNDED: 'done',
  };

  const params = new URLSearchParams(location.search);
  let orderNo = params.get('no');
  let view = params.get('view') === 'seller' ? 'seller' : 'buyer';
  const seg = document.getElementById('seg');
  let detail = null;
  const scrollEl = document.querySelector('.scroll');

  const statusText = (s) => (view === 'seller' ? STATUS_TEXT_SELLER[s] : STATUS_TEXT[s]) || s;
  const tipText = (s) => (view === 'seller' ? TIP_SELLER[s] : TIP[s]) || '';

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

  /* 删除订单：列表与详情共用确认流程；onDone 缺省返回列表 */
  function confirmDelete(no, onDone) {
    openModal(`<h3>删除订单</h3>
      <p>删除后该订单将从你的${view === 'seller' ? '卖出' : '买到'}列表中隐藏，交易记录仍保留在平台，对方不受影响。</p>
      <div class="modal-foot"><button class="btn btn-ghost" id="mC">再想想</button><button class="btn" id="mOk">确认删除</button></div>`);
    $('mC').onclick = closeModal;
    $('mOk').onclick = async () => {
      closeModal();
      const res = await api.deleteOrder(no);
      if (res.code !== 0) { toast(res.message); return; }
      toast('订单已删除');
      if (onDone) onDone();
      else location.href = 'order.html?view=' + view;
    };
  }

  /* ==================== 列表 ==================== */
  function syncSeg() {
    if (!seg) return;
    [...seg.children].forEach((x) => x.classList.toggle('active', x.dataset.view === view));
  }

  async function renderList() {
    el.headTitle.textContent = view === 'seller' ? '我卖出的' : '我买到的';
    el.statusHead.style.display = 'none';
    el.actionFoot.innerHTML = '';
    syncSeg();

    const res = await api.listOrders(null, view);
    if (res.code !== 0) {
      scrollEl.innerHTML = `<div class="empty"><div class="ico">🗂️</div><p>${res.message}</p></div>`;
      return;
    }
    const list = res.data.list || [];
    if (!list.length) {
      scrollEl.innerHTML = view === 'seller'
        ? `<div class="empty">
             <div class="ico">💰</div>
             <p>还没有卖出记录</p>
             <span>发布一件闲置，等待买家下单</span>
             <button class="btn" onclick="location.href='publish.html'">去发布闲置</button>
           </div>`
        : `<div class="empty">
             <div class="ico">🧾</div>
             <p>还没有订单</p>
             <span>去首页看看有没有心仪的闲置</span>
             <button class="btn" onclick="location.href='home.html'">去逛逛</button>
           </div>`;
      return;
    }

    const badgeCls = (s) => {
      if (s === 'UNPAID') return 'orange';
      if (s === 'CANCELLED') return 'gray';
      if (s === 'FINISHED' || s === 'REVIEWED' || s === 'REFUNDED') return 'green';
      if (s === 'REFUNDING') return 'orange';
      return 'purple';
    };

    // 可删除的终态：买家 4 种、卖家 2 种（与详情页操作栏一致）
    const canDelete = (s) => (view === 'seller'
      ? (s === 'CANCELLED' || s === 'REFUNDED')
      : (s === 'CANCELLED' || s === 'FINISHED' || s === 'REVIEWED' || s === 'REFUNDED'));

    const rows = list.map((o) => `
      <div class="row-card" data-no="${o.orderNo}" style="cursor:pointer">
        <div class="row-main">
          <div class="row-thumb">${o.cover ? `<img src="${o.cover}" alt="">` : '📦'}</div>
          <div class="row-info">
            <div class="row-title">${o.title || '订单 ' + o.orderNo}</div>
            <div class="row-sub">
              <span class="badge ${badgeCls(o.status)}">${statusText(o.status)}</span>
              <span>${o.createTime || ''}</span>
            </div>
            <div class="row-price">¥${o.price}</div>
          </div>
        </div>
        ${canDelete(o.status) ? `
        <div class="row-actions">
          <button class="btn-s" data-del="${o.orderNo}">删除订单</button>
        </div>` : ''}
      </div>`).join('');

    scrollEl.innerHTML = `<div class="list" style="padding-top:8px">${rows}</div>`;
    scrollEl.querySelectorAll('.row-card').forEach((n) => {
      n.addEventListener('click', () => {
        location.href = 'order.html?view=' + view + '&no=' + n.dataset.no;
      });
      const del = n.querySelector('[data-del]');
      if (del) {
        del.addEventListener('click', (e) => {
          e.stopPropagation();
          confirmDelete(del.dataset.del, renderList);
        });
      }
    });
  }

  /* ==================== 详情 ==================== */
  async function renderDetail() {
    el.headTitle.textContent = '订单详情';
    el.statusHead.style.display = '';
    if (seg) seg.parentElement.style.display = 'none';

    const res = await api.getOrder(orderNo);
    if (res.code !== 0) {
      scrollEl.innerHTML = `
        <div class="empty"><div class="ico">🗂️</div><p>${res.message || '订单不存在'}</p>
        <button class="btn" onclick="location.href='order.html?view=${view}'">返回列表</button></div>`;
      el.actionFoot.innerHTML = '';
      return;
    }
    detail = res.data;
    const items = detail.items && detail.items.length ? detail.items : [];
    const first = items[0] || {};

    el.statusHead.className = 'status-head ' + (HEAD_CLASS[detail.status] || '');
    el.sMain.textContent = statusText(detail.status);
    el.sSub.textContent = tipText(detail.status);

    // 商品卡片可点：跳商品详情（详情接口 items 里带 productId）
    el.goodsList.innerHTML = items.map((it) => {
      const clickable = it.productId != null;
      return `
      <div class="row-card"${clickable ? ` data-pid="${it.productId}" style="margin-bottom:8px;cursor:pointer"` : ' style="margin-bottom:8px"'}>
        <div class="order-goods">
          <div class="row-thumb">${it.cover ? `<img src="${it.cover}" alt="">` : '📦'}</div>
          <div class="cart-info">
            <div class="row-title">${it.title}</div>
            <div class="row-sub"><span>×${it.quantity}</span></div>
          </div>
          <div class="row-price">¥${it.price}${clickable ? '<span style="margin-left:6px;color:var(--c-text-2,#999)">›</span>' : ''}</div>
        </div>
      </div>`;
    }).join('') || `<div class="row-card"><div class="order-goods">
        <div class="row-thumb">📦</div><div class="cart-info">
        <div class="row-title">${first.title || '订单商品'}</div></div></div></div>`;

    el.goodsList.querySelectorAll('.row-card[data-pid]').forEach((n) => {
      n.addEventListener('click', () => {
        // back 参数：商品详情页的返回键回到本订单详情（层级：订单详情 → 商品详情）
        location.href = 'product.html?id=' + n.dataset.pid +
          '&back=' + encodeURIComponent('order.html?no=' + orderNo + '&view=' + view);
      });
    });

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
    if (view === 'seller') {
      if (o.status === 'PAID') {
        acts.push({ k: 'ship', t: '立即发货', primary: true });
      } else if (o.status === 'UNPAID') {
        acts.push({ k: 'wait', t: '等待买家付款', disabled: true });
      } else if (o.status === 'SHIPPED') {
        acts.push({ k: 'wait', t: '等待买家确认收货', disabled: true });
      } else if (o.status === 'REFUNDING') {
        acts.push({ k: 'wait', t: '买家申请退款中', disabled: true });
      } else if (o.status === 'CANCELLED' || o.status === 'REFUNDED') {
        acts.push({ k: 'delete', t: '删除订单' });
      } else {
        acts.push({ k: 'wait', t: '订单已结束', disabled: true });
      }
    } else if (o.status === 'UNPAID') {
      acts.push({ k: 'cancel', t: '取消订单' });
      acts.push({ k: 'pay', t: '去支付', primary: true });
    } else if (o.status === 'PAID') {
      acts.push({ k: 'refund', t: '申请退款' });
      acts.push({ k: 'wait', t: '等待卖家发货', primary: true, disabled: true });
    } else if (o.status === 'SHIPPED') {
      acts.push({ k: 'refund', t: '申请退款' });
      acts.push({ k: 'receive', t: '确认收货', primary: true });
    } else if (o.status === 'FINISHED') {
      acts.push({ k: 'delete', t: '删除订单' });
      acts.push({ k: 'review', t: '去评价', primary: true });
    } else if (o.status === 'REFUNDING') {
      acts.push({ k: 'wait', t: '退款处理中', disabled: true });
    } else {
      acts.push({ k: 'delete', t: '删除订单' });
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

    if (act === 'ship') {
      openModal(`<h3>确认发货</h3><p>确认已将商品交给买家或送达约定地点？发货后等待买家确认收货。</p>
        <div class="modal-foot"><button class="btn btn-ghost" id="mC">再想想</button><button class="btn" id="mOk">确认发货</button></div>`);
      $('mC').onclick = closeModal;
      $('mOk').onclick = async () => {
        closeModal();
        const res = await api.shipOrder(orderNo);
        if (res.code !== 0) { toast(res.message); return; }
        toast('已发货，等待买家确认收货');
        await renderDetail();
      };
      return;
    }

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
      return;
    }

    if (act === 'delete') {
      confirmDelete(orderNo);
    }
  });

  // 返回键定级：详情 → 列表 → 个人中心，永不回退浏览器历史（避免列表/详情互相嵌套）
  el.back.addEventListener('click', () => {
    location.href = orderNo ? 'order.html?view=' + view : 'me.html';
  });

  /* ==================== 启动 ==================== */
  if (seg) {
    seg.addEventListener('click', (e) => {
      const b = e.target.closest('button[data-view]');
      if (!b || b.dataset.view === view) return;
      view = b.dataset.view;
      history.replaceState(null, '', 'order.html?view=' + view);
      renderList();
    });
  }

  if (orderNo) {
    renderDetail();
  } else {
    renderList();
  }
})();
