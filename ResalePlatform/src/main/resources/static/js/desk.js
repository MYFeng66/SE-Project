/* ==========================================================
   desk.js —— 客服工作台（真实接口）
   工单列表：GET /cs/tickets
   回复：   POST /cs/tickets/{id}/reply
   转派：   POST /cs/tickets/{id}/forward
   订单：   GET /orders/{orderNo}（只读）
   注意：后端暂无「读取工单历史消息」「修改工单状态」接口，
         页面据实标注，不做假动作。
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = { chat: $('chat'), reply: $('reply'), btnSend: $('btnSend'), toast: $('toast'),
               mask: $('mask'), modal: $('modal') };

  let tickets = [];
  let current = null;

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
  const shortTime = (t) => (t || '').replace('T', ' ').slice(11, 16);

  const STATUS = {
    PENDING: { text: '待处理', cls: 'orange' },
    PROCESSING: { text: '处理中', cls: 'purple' },
    DONE: { text: '已处理', cls: 'green' },
  };

  const ORDER_TEXT = {
    UNPAID: '待付款', PAID: '已付款', SHIPPED: '已发货', FINISHED: '已完成',
    TO_REVIEW: '待评价', REVIEWED: '已评价', CANCELLED: '已取消',
    REFUNDING: '退款中', REFUNDED: '已退款',
  };
  const ORDER_BADGE = {
    UNPAID: 'orange', PAID: 'purple', SHIPPED: 'purple', FINISHED: 'green',
    TO_REVIEW: 'orange', REVIEWED: 'green', CANCELLED: 'gray',
    REFUNDING: 'orange', REFUNDED: 'green',
  };

  /* ---------- 顶部信息 ---------- */
  async function loadMe() {
    const res = await api.me();
    if (res.code !== 0) return;
    const box = document.querySelector('.topbar-d');
    if (box) {
      const av = box.querySelector('.avatar-s');
      if (av) av.textContent = (res.data.nickname || '客').slice(0, 1);
    }
  }

  /* ---------- 工单列表 ---------- */
  async function loadTickets() {
    const res = await api.tickets();
    if (res.code !== 0) {
      toast(res.message || '工单加载失败');
      return;
    }
    tickets = res.data.list || [];
    renderSide();
    if (tickets.length) selectTicket(tickets[0].id);
    else renderEmptyChat();
  }

  function renderSide() {
    const nav = document.querySelector('.side-nav');
    if (!nav) return;
    const pending = tickets.filter((t) => t.status === '待处理').length;
    const doing = tickets.filter((t) => t.status === '处理中').length;

    nav.innerHTML = `
      <div style="font-size:12px;color:var(--c-text-3);padding:4px 12px 8px">待处理 ${pending} · 处理中 ${doing}</div>
      ${tickets.map((t) => `
        <button class="side-item${current && t.id === current.id ? ' on' : ''}" data-t="${t.id}">
          ${t.user} · ${(t.content || '').slice(0, 10)}
          <span class="n">${shortTime(t.time)}</span>
        </button>`).join('') || '<div style="padding:12px;color:var(--c-text-3);font-size:13px">暂无工单</div>'}`;

    nav.querySelectorAll('.side-item[data-t]').forEach((b) => {
      b.addEventListener('click', () => selectTicket(Number(b.dataset.t)));
    });
  }

  /* ---------- 选中工单 ---------- */
  function selectTicket(id) {
    current = tickets.find((t) => t.id === id) || null;
    if (!current) return;
    renderSide();
    loadOrderPanel(current.orderNo);

    const top = document.querySelector('.topbar-d');
    if (top) {
      const h2 = top.querySelector('h2');
      if (h2) h2.textContent = `${current.user} · ${current.content || '工单'}`;
      const roleTag = top.querySelector('.role');
      if (roleTag) roleTag.textContent = '工单 #' + current.id;
      const badge = top.querySelector('.badge');
      if (badge) {
        const s = STATUS[current.status] || { text: current.status, cls: 'gray' };
        badge.className = 'badge ' + s.cls;
        badge.textContent = s.text;
      }
    }

    el.chat.innerHTML = `
      <div class="chat-tip">${current.time || ''}</div>
      <div class="msg them">
        <div class="av">${(current.user || '用').slice(0, 1)}</div>
        <div class="bubble">${current.content || '（无内容）'}</div>
      </div>
      <div class="chat-tip">历史消息接口未实现，仅显示工单标题；本次会话内的回复会实时插入</div>`;
  }

  function renderEmptyChat() {
    const top = document.querySelector('.topbar-d');
    if (top) {
      const h2 = top.querySelector('h2');
      if (h2) h2.textContent = '暂无工单';
      const roleTag = top.querySelector('.role');
      if (roleTag) roleTag.textContent = '';
    }
    el.chat.innerHTML = '<div class="chat-tip">当前没有待处理工单</div>';
    resetOrderPanel('未选择工单');
  }

  /* ---------- 关联订单（只读，GET /orders/{orderNo}） ---------- */
  function resetOrderPanel(msg) {
    $('oTitle').textContent = msg || '该工单未关联订单';
    $('oNo').textContent = '—';
    $('oAmount').textContent = '—';
    const st = $('oStatus');
    st.textContent = '—';
    st.className = 'badge gray';
  }

  async function loadOrderPanel(orderNo) {
    if (!orderNo) { resetOrderPanel('该工单未关联订单'); return; }
    const res = await api.getOrder(orderNo);
    if (res.code !== 0) { resetOrderPanel(res.message || '订单加载失败'); return; }
    const o = res.data;
    const first = (o.items && o.items[0]) || {};
    $('oTitle').textContent = first.title || '订单商品';
    $('oNo').textContent = o.orderNo;
    $('oAmount').textContent = '¥' + o.totalAmount;
    const st = $('oStatus');
    st.textContent = ORDER_TEXT[o.status] || o.status;
    st.className = 'badge ' + (ORDER_BADGE[o.status] || 'gray');
  }

  /* ---------- 发送回复 ---------- */
  async function send() {
    const text = el.reply.value.trim();
    if (!text) { toast('请先输入回复内容'); return; }
    if (!current) { toast('请先选择工单'); return; }

    const res = await api.replyTicket(current.id, text);
    if (res.code !== 0) { toast(res.message); return; }

    const wrap = document.createElement('div');
    wrap.className = 'msg me';
    wrap.innerHTML = '<div class="bubble"></div><div class="av">客</div>';
    wrap.querySelector('.bubble').textContent = text;
    el.chat.appendChild(wrap);
    el.chat.scrollTop = el.chat.scrollHeight;

    el.reply.value = '';
    toast('已回复用户');
    await loadTickets();
  }

  el.btnSend.addEventListener('click', send);
  el.reply.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); send(); }
  });

  document.querySelectorAll('.quick button').forEach((b) => {
    b.addEventListener('click', () => { el.reply.value = b.textContent; el.reply.focus(); });
  });

  /* ---------- 转派 ---------- */
  $('btnForward').addEventListener('click', async () => {
    if (!current) { toast('请先选择工单'); return; }
    const res = await api.forwardTicket(current.id, '需管理员裁决');
    if (res.code !== 0) { toast(res.message); return; }
    toast('已转派给管理员处理');
    const tip = document.createElement('div');
    tip.className = 'chat-tip';
    tip.textContent = '已转派管理员 · 等待裁决';
    el.chat.appendChild(tip);
    el.chat.scrollTop = el.chat.scrollHeight;
  });

  /* ---------- 标记已处理（后端暂无状态接口） ---------- */
  $('btnDone').addEventListener('click', () => {
    toast('后端暂未提供「修改工单状态」接口，无法标记（已在接口契约中标注未实现）');
  });

  /* ---------- 查看订单（只读，GET /orders/{orderNo}） ---------- */
  $('btnViewOrder').addEventListener('click', async () => {
    if (!current) { toast('请先选择工单'); return; }
    if (!current.orderNo) { toast('该工单未关联订单'); return; }
    const res = await api.getOrder(current.orderNo);
    if (res.code !== 0) { toast(res.message); return; }
    const o = res.data;
    const items = o.items || [];
    openModal(`
      <h3>订单 ${o.orderNo}</h3>
      <div class="kv"><span>商品</span><b>${items.length ? items[0].title : '—'}</b></div>
      <div class="kv"><span>金额</span><b>¥${o.totalAmount}</b></div>
      <div class="kv"><span>状态</span><b>${ORDER_TEXT[o.status] || o.status}</b></div>
      <div class="kv"><span>买家</span><b>${o.receiverName || '—'}</b></div>
      <div class="kv"><span>收货信息</span><b>${o.receiverPhone || '—'} ${o.receiverAddress || ''}</b></div>
      <div class="modal-foot" style="margin-top:16px"><button class="btn" id="mC">关闭</button></div>`);
    $('mC').onclick = closeModal;
  });

  /* ---------- 启动 ---------- */
  loadMe();
  loadTickets();
})();
