/* ==========================================================
   message.js —— 消息（会话列表 + 聊天详情）
   接口：GET  /messages/conversations
         GET  /messages/conversations/{conversationId}/messages
         POST /messages/conversations/{conversationId}/messages
         POST /messages/cs
         GET  /messages/cs/messages
         POST /messages/cs/messages
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const listEl = $('convList');
  const emptyEl = $('msgEmpty');
  const noticeEl = $('msgNotice');
  const listView = $('listView');
  const chatView = $('chatView');
  const threadEl = $('chatThread');
  const inputEl = $('chatInput');
  const sendBtn = $('chatSend');
  const tabbar = $('tabbar');

  const ESC = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };
  function esc(s) { return String(s == null ? '' : s).replace(/[&<>"']/g, (c) => ESC[c]); }

  function toast(msg) {
    const t = $('toast');
    t.textContent = msg;
    t.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => t.classList.remove('show'), 2000);
  }

  let meId = null;
  let chats = [];
  let current = null;
  let pollTimer = null;

  const pad2 = (n) => String(n).padStart(2, '0');

  function fmtTime(v) {
    if (!v) return '';
    const d = new Date(String(v).replace(' ', 'T'));
    if (isNaN(d.getTime())) return String(v);
    const hm = pad2(d.getHours()) + ':' + pad2(d.getMinutes());
    if (d.toDateString() === new Date().toDateString()) return hm;
    return (d.getMonth() + 1) + '-' + pad2(d.getDate()) + ' ' + hm;
  }

  function convOf(x) {
    const type = x.type === 'CS' ? 'CS' : 'SELLER';
    return {
      id: String(x.conversationId != null ? x.conversationId : (x.id != null ? x.id : (type === 'CS' ? 'cs' : ''))),
      type,
      name: x.peerName || (x.sellerId != null ? '卖家 #' + x.sellerId : (type === 'CS' ? '官方客服' : '未知用户')),
      avatar: x.peerAvatar || x.avatar || '',
      last: x.lastMessage || x.last || '',
      time: fmtTime(x.lastTime || x.time),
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
    const item = chats.find((c) => c.id === row.dataset.id && c.type === row.dataset.type);
    if (item) openChat(item);
  });

  function showNotice(text) {
    noticeEl.textContent = text;
    noticeEl.style.display = '';
  }

  function chatUrl(item) {
    const p = new URLSearchParams();
    p.set('type', item.type);
    if (item.type !== 'CS') {
      p.set('conversationId', item.id);
      if (item.name) p.set('peerName', item.name);
    }
    return 'message.html?' + p.toString();
  }

  function openChat(item) {
    current = item;
    item.unread = 0;
    listView.style.display = 'none';
    tabbar.style.display = 'none';
    chatView.style.display = 'flex';
    $('chatTitle').textContent = item.name;
    history.replaceState(null, '', chatUrl(item));

    threadEl.innerHTML = '<div class="chat-empty">加载中…</div>';
    loadThread();
    clearInterval(pollTimer);
    pollTimer = setInterval(loadThread, 5000);
  }

  function closeChat() {
    current = null;
    clearInterval(pollTimer);
    pollTimer = null;
    chatView.style.display = 'none';
    listView.style.display = 'flex';
    tabbar.style.display = '';
    history.replaceState(null, '', 'message.html');
    loadConversations();
  }

  $('chatBack').addEventListener('click', closeChat);

  async function loadConversations() {
    const [meRes, r] = await Promise.all([api.me(), api.listConversations()]);
    if (meRes.code === 0 && meRes.data) meId = meRes.data.userId;

    noticeEl.style.display = 'none';
    if (r.code !== 0) {
      listEl.innerHTML = '';
      emptyEl.style.display = 'none';
      showNotice(r.message || '消息加载失败，请稍后重试');
      return;
    }
    chats = (Array.isArray(r.data) ? r.data : []).map(convOf);
    chats.sort((a, b) => (b.type === 'CS' ? 1 : 0) - (a.type === 'CS' ? 1 : 0));
    render(chats);
  }

  function openFromQuery() {
    const p = new URLSearchParams(location.search);
    const qType = (p.get('type') || '').toUpperCase();
    const qid = p.get('conversationId') || '';
    if (!qType && !qid) return;

    let item = null;
    if (qid) item = chats.find((c) => String(c.id) === String(qid) && (!qType || c.type === qType)) || null;
    if (!item && qType === 'CS') item = chats.find((c) => c.type === 'CS') || null;
    if (item && p.get('peerName')) item = Object.assign({}, item, { name: p.get('peerName') });
    if (!item) {
      if (qType === 'CS') {
        item = { id: 'cs', type: 'CS', name: '官方客服', avatar: '', last: '', time: '', unread: 0 };
      } else if (qid) {
        item = { id: String(qid), type: 'SELLER', name: p.get('peerName') || '会话', avatar: '', last: '', time: '', unread: 0 };
      }
    }
    if (item) openChat(item);
  }

  async function loadThread() {
    if (!current) return;
    const r = current.type === 'CS'
      ? await api.csMessages(1, 200)
      : await api.conversationMessages(current.id, 1, 200);
    if (!current) return;
    if (r.code !== 0) {
      threadEl.innerHTML = '<div class="chat-empty">' + esc(r.message || '消息加载失败') + '</div>';
      return;
    }
    const list = Array.isArray(r.data) ? r.data : ((r.data && r.data.list) || []);
    renderThread(list);
  }

  function renderThread(list) {
    if (!list.length) {
      threadEl.innerHTML = '<div class="chat-empty">暂无消息，发条消息聊聊吧</div>';
      return;
    }
    const atBottom = threadEl.scrollHeight - threadEl.scrollTop - threadEl.clientHeight < 40;
    threadEl.innerHTML = list.map((m) => {
      const mine = typeof m.fromMe === 'boolean'
        ? m.fromMe
        : (m.senderId != null && meId != null && String(m.senderId) === String(meId));
      return '<div class="chat-row' + (mine ? ' mine' : '') + '">' +
        '<div class="chat-bubble">' + esc(m.content) +
          '<div class="chat-time">' + esc(fmtTime(m.createTime)) + '</div>' +
        '</div></div>';
    }).join('');
    if (atBottom) threadEl.scrollTop = threadEl.scrollHeight;
  }

  async function sendMessage() {
    if (!current) return;
    const text = inputEl.value.trim();
    if (!text) { toast('请输入消息内容'); return; }
    if (text.length > 1000) { toast('消息不能超过 1000 字'); return; }

    sendBtn.disabled = true;
    const r = current.type === 'CS'
      ? await api.sendCsMessage(text)
      : await api.sendConversationMessage(current.id, text);
    sendBtn.disabled = false;

    if (r.code !== 0) { toast(r.message || '发送失败'); return; }
    inputEl.value = '';
    await loadThread();
    threadEl.scrollTop = threadEl.scrollHeight;
  }

  sendBtn.addEventListener('click', sendMessage);
  inputEl.addEventListener('keydown', (e) => {
    if (e.key === 'Enter') { e.preventDefault(); sendMessage(); }
  });

  async function load() {
    if (!api.session.token()) {
      location.replace('login.html?next=' + encodeURIComponent('message.html'));
      return;
    }
    await loadConversations();
    openFromQuery();
  }

  load();
})();
