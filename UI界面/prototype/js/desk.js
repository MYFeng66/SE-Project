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
  const el = { chat: $('chat'), reply: $('reply'), btnSend: $('btnSend'), toast: $('toast') };

  let tickets = [];
  let current = null;

  function toast(msg, ms) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), ms || 2200);
  }

  const fmt = (t) => (t || '').replace('T', ' ').slice(0, 16);
  const shortTime = (t) => (t || '').replace('T', ' ').slice(11, 16);

  const STATUS = {
    PENDING: { text: '待处理', cls: 'orange' },
    PROCESSING: { text: '处理中', cls: 'purple' },
    DONE: { text: '已处理', cls: 'green' },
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

  /* ---------- 查看订单（只读） ---------- */
  $('btnViewOrder').addEventListener('click', async () => {
    if (!current) { toast('请先选择工单'); return; }
    // 工单列表未返回 orderNo 时，提示从标题里取不到
    const top = document.querySelector('.topbar-d h2');
    toast('请在上方「订单查询」菜单输入订单号查看');
  });

  /* ---------- 启动 ---------- */
  loadMe();
  loadTickets();
})();
