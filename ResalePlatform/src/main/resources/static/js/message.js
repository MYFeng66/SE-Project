/* ==========================================================
   message.js —— 消息（QQ 式会话列表：卖家私聊 + 官方客服）
   接口：GET /messages/conversations（后端待实现）
   未登录或接口不可用时展示演示会话，便于预览界面
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const listEl = $('convList');
  const emptyEl = $('msgEmpty');
  const noticeEl = $('msgNotice');

  const ESC = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };
  function esc(s) { return String(s == null ? '' : s).replace(/[&<>"']/g, (c) => ESC[c]); }

  function toast(msg) {
    const t = $('toast');
    t.textContent = msg;
    t.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => t.classList.remove('show'), 2000);
  }

  /* 后端未就绪时的演示会话 */
  const DEMO = [
    { conversationId: 'cs', type: 'CS', peerName: '官方客服',
      peerAvatar: '', lastMessage: '您好，退款、申诉等售后问题都可以在这里咨询',
      lastTime: '刚刚', unread: 1 },
    { conversationId: 'u7', type: 'SELLER', peerName: '陈同学',
      peerAvatar: '', lastMessage: '还在的，明天下午三点图书馆门口方便吗？',
      lastTime: '12:30', unread: 2 },
    { conversationId: 'u9', type: 'SELLER', peerName: '李同学',
      peerAvatar: '', lastMessage: '好的，我看看细节图',
      lastTime: '昨天', unread: 0 },
    { conversationId: 'u12', type: 'SELLER', peerName: '王同学',
      peerAvatar: '', lastMessage: '这辆自行车还在吗？',
      lastTime: '11-30', unread: 0 },
  ];

  function convOf(x) {
    return {
      id: String(x.conversationId == null ? '' : x.conversationId),
      type: x.type === 'CS' ? 'CS' : 'SELLER',
      name: x.peerName || x.name || '未知用户',
      avatar: x.peerAvatar || x.avatar || '',
      last: x.lastMessage || x.last || '',
      time: x.lastTime || x.time || '',
      unread: Number(x.unread) || 0,
    };
  }

  const CS_ICON =
    '<svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" ' +
    'stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">' +
    '<path d="M4 13a8 8 0 1 1 16 0v3.5a2.5 2.5 0 0 1-2.5 2.5H13"></path>' +
    '<circle cx="8" cy="12" r="1.1" fill="currentColor" stroke="none"></circle>' +
    '<circle cx="12" cy="12" r="1.1" fill="currentColor" stroke="none"></circle>' +
    '<circle cx="16" cy="12" r="1.1" fill="currentColor" stroke="none"></circle></svg>';

  function avatarHtml(c) {
    if (c.avatar) return '<div class="conv-avatar"><img src="' + esc(c.avatar) + '" alt=""></div>';
    if (c.type === 'CS') return '<div class="conv-avatar cs">' + CS_ICON + '</div>';
    return '<div class="conv-avatar">' + esc(c.name.slice(0, 1)) + '</div>';
  }

  function render(items) {
    if (!items.length) {
      listEl.innerHTML = '';
      emptyEl.style.display = '';
      return;
    }
    emptyEl.style.display = 'none';
    listEl.innerHTML = items.map((c) => {
      const unread = c.unread > 99 ? '99+' : c.unread;
      return '<div class="conv" data-id="' + esc(c.id) + '" data-type="' + esc(c.type) + '">' +
        avatarHtml(c) +
        '<div class="conv-main">' +
          '<div class="conv-top">' +
            '<span class="conv-name">' + esc(c.name) + '</span>' +
            (c.type === 'CS' ? '<span class="conv-tag">官方</span>' : '') +
            '<span class="conv-time">' + esc(c.time) + '</span>' +
          '</div>' +
          '<div class="conv-bottom">' +
            '<span class="conv-last">' + esc(c.last) + '</span>' +
            (c.unread ? '<span class="conv-unread">' + unread + '</span>' : '') +
          '</div>' +
        '</div>' +
      '</div>';
    }).join('');
  }

  listEl.addEventListener('click', (e) => {
    const row = e.target.closest('.conv');
    if (!row) return;
    toast(row.dataset.type === 'CS'
      ? '客服会话详情接口待接入'
      : '聊天详情接口待接入，后端实现后可进入对话');
  });

  function showNotice(text) {
    noticeEl.textContent = text;
    noticeEl.style.display = '';
  }

  async function load() {
    if (!api.session.token()) {
      showNotice('未登录：以下为演示会话，登录并接入接口后显示真实消息');
      render(DEMO.map(convOf));
      return;
    }
    const r = await api.listConversations();
    if (r.code === 0 && Array.isArray(r.data)) {
      render(r.data.map(convOf));
      return;
    }
    showNotice('消息接口暂未接入：以下为演示会话');
    render(DEMO.map(convOf));
  }

  load();
})();
