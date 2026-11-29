/* ==========================================================
   order.js —— 界面7 订单详情与支付
   覆盖需求：REQ-021 模拟支付（成功/失败二选一）、REQ-022 状态流转、
             REQ-025 退款、REQ-036 幂等、REQ-023 下单后不可改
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

  let orderNo = new URLSearchParams(location.search).get('no') || 'O20261026001';
  const hash = location.hash || '';
  if (hash.indexOf('shipped') >= 0) orderNo = 'O20261025008';
  if (hash.indexOf('finished') >= 0) orderNo = 'O20261022003';

  const HEAD_CLASS = {
    UNPAID: '', PAID: '', SHIPPED: '', FINISHED: 'done', TO_REVIEW: 'warn',
    REVIEWED: 'done', CANCELLED: 'off', REFUNDING: 'warn', REFUNDED: 'done',
  };

  function toast(msg, ms) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), ms || 2200);
  }
  function openModal(html) { el.modal.innerHTML = html; el.mask.classList.add('show'); }
  function closeModal() { el.mask.classList.remove('show'); }
  el.mask.addEventListener('click', (e) => { if (e.target === el.mask) closeModal(); });

  /* ---------- 渲染 ---------- */
  function render() {
    const res = mock.getOrder(orderNo);
    if (res.code !== 0) {
      document.querySelector('.scroll').innerHTML = `
        <div class="empty"><div class="ico">🗂️</div><p>订单不存在</p>
        <button class="btn" onclick="location.href='home.html'">返回首页</button></div>`;
      el.actionFoot.innerHTML = '';
      return;
    }
    const o = res.data;

    el.statusHead.className = 'status-head ' + (HEAD_CLASS[o.status] || '');
    el.sMain.textContent = o.statusText;
    el.sSub.textContent = o.tip || '';

    el.goodsList.innerHTML = `
      <div class="row-card">
        <div class="order-goods">
          <div class="row-thumb">${o.emoji}</div>
          <div class="cart-info">
            <div class="row-title">${o.title}</div>
            <div class="row-sub"><span>卖家 ${o.seller}</span><span>×${o.qty}</span></div>
          </div>
          <div class="row-price">¥${o.price * o.qty}</div>
        </div>
      </div>`;

    el.rName.textContent = o.receiver.name + ' · ' + o.receiver.phone;
    el.rAddr.textContent = o.receiver.address;
    el.oNo.textContent = o.orderNo;
    el.oTime.textContent = o.createTime;
    el.oAmount.textContent = '¥' + o.price * o.qty;

    renderActions(o);
  }

  /* ---------- 操作栏：完全由状态决定（图6） ---------- */
  function renderActions(o) {
    const acts = [];
    switch (o.status) {
      case 'UNPAID':
        acts.push({ k: 'cancel', t: '取消订单' });
        acts.push({ k: 'pay', t: '去支付', primary: true });
        break;
      case 'PAID':
        acts.push({ k: 'refund', t: '申请退款' });
        acts.push({ k: 'wait', t: '等待卖家发货', primary: true, disabled: true });
        break;
      case 'SHIPPED':
        acts.push({ k: 'refund', t: '申请退款' });
        acts.push({ k: 'receive', t: '确认收货', primary: true });
        break;
      case 'FINISHED':
        acts.push({ k: 'review', t: '去评价', primary: true });
        break;
      case 'REFUNDING':
        acts.push({ k: 'wait', t: '退款处理中', disabled: true });
        break;
      default:
        acts.push({ k: 'wait', t: '订单已结束', disabled: true });
    }

    el.actionFoot.innerHTML = acts.map((a) => `
      <button class="btn${a.primary ? '' : ' btn-ghost'}" data-act="${a.k}"
        style="${a.primary ? 'margin-left:auto' : ''}" ${a.disabled ? 'disabled' : ''}>${a.t}</button>`).join('');
  }

  /* ---------- 支付：模拟成功/失败二选一（REQ-021） ---------- */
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
      const requestId = 'req-' + Date.now();          // 幂等键（REQ-036）
      const res = await mock.payOrder(orderNo, result, requestId);
      if (res.code !== 0 && res.code !== 40902) {
        openModal(`<h3>支付失败</h3><p>${res.message}。订单仍为「待付款」，可重新支付。</p>
          <div class="modal-foot"><button class="btn" id="mRetry">重新支付</button></div>`);
        $('mRetry').onclick = () => { closeModal(); openPayModal(); };
        return;
      }
      if (res.code === 40902) { toast(res.message); render(); return; }
      toast(res.message === 'ok' ? '支付成功，已通知卖家发货' : res.message);
      render();
    };
  }

  /* ---------- 点击操作 ---------- */
  el.actionFoot.addEventListener('click', (e) => {
    const btn = e.target.closest('button[data-act]');
    if (!btn) return;
    const act = btn.dataset.act;

    if (act === 'pay') return openPayModal();

    if (act === 'receive') {
      openModal(`<h3>确认收货</h3><p>确认已收到商品且无误？确认后订单完成，可评价卖家。</p>
        <div class="modal-foot"><button class="btn btn-ghost" id="mC">再等等</button><button class="btn" id="mOk">确认收货</button></div>`);
      $('mC').onclick = closeModal;
      $('mOk').onclick = async () => {
        closeModal();
        await mock.receiveOrder(orderNo);
        toast('已确认收货，订单完成');
        render();
      };
      return;
    }

    if (act === 'refund') {
      const isShipped = mock.getOrder(orderNo).data.status === 'SHIPPED';
      openModal(`
        <h3>申请退款</h3>
        <p>${isShipped
          ? '商品已发货：需先联系卖家退货，卖家收到货后退款。'
          : '商品未发货：卖家同意后<b>全额退款</b>；不同意则转客服 / 管理员处理。'}</p>
        <div class="addr-field"><label>退款原因</label>
          <textarea id="rfReason" rows="3" placeholder="请说明退款原因，便于卖家处理"></textarea></div>
        <div class="modal-foot" style="margin-top:16px">
          <button class="btn btn-ghost" id="mC">取消</button><button class="btn" id="mOk">提交申请</button>
        </div>`);
      $('mC').onclick = closeModal;
      $('mOk').onclick = async () => {
        const reason = $('rfReason').value.trim();
        const res = await mock.applyRefund(orderNo, reason);
        if (res.code !== 0) { toast(res.message); return; }
        closeModal();
        toast('退款申请已提交，等待卖家处理');
        render();
      };
      return;
    }

    if (act === 'cancel') {
      openModal(`<h3>取消订单</h3><p>取消后订单不可恢复，商品将恢复可售。</p>
        <div class="modal-foot"><button class="btn btn-ghost" id="mC">不取消</button><button class="btn" id="mOk">确认取消</button></div>`);
      $('mC').onclick = closeModal;
      $('mOk').onclick = () => {
        closeModal();
        const o = mock.orders.find((x) => x.orderNo === orderNo);
        o.status = 'CANCELLED';
        toast('订单已取消');
        render();
      };
      return;
    }

    if (act === 'review') { location.href = 'review.html?order=' + orderNo; }
  });

  el.back.addEventListener('click', () => (history.length > 1 ? history.back() : (location.href = 'home.html')));

  /* ---------- 截图辅助：#pay 直接弹出支付弹窗 ---------- */
  render();
  if (hash.indexOf('pay') >= 0) setTimeout(openPayModal, 200);
})();
