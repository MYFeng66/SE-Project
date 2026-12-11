/* ==========================================================
   message.js —— 消息（会话列表 + 聊天详情）
   接口：GET  /messages/conversations
         GET  /messages/conversations/{conversationId}/messages?size=50        首次：最近一页
         GET  /messages/conversations/{conversationId}/messages?size=50        轮询：最近一页（追加新消息 + 同步已读状态）
         GET  /messages/conversations/{conversationId}/messages?beforeId=100&size=20 上滑：更早
         POST /messages/conversations/{conversationId}/messages
         POST /messages/conversations/{conversationId}/read        标记已读
         POST /messages/cs
         GET  /messages/cs/messages（游标参数同上）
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
  let meNickname = '';
  let meAvatar = '';
  let chats = [];
  let current = null;
  let externalEntry = false;
  let pollTimer = null;

  const PAGE = 50;
  const thread = { firstId: null, lastId: null, noMore: false, loadingOlder: false, polling: false };

  const pad2 = (n) => String(n).padStart(2, '0');

  function fmtTime(v) {
    if (!v) return '';
    const d = new Date(String(v).replace(' ', 'T'));
    if (isNaN(d.getTime())) return String(v);
    const hm = pad2(d.getHours()) + ':' + pad2(d.getMinutes());
    if (d.toDateString() === new Date().toDateString()) return hm;
    return (d.getMonth() + 1) + '-' + pad2(d.getDate()) + ' ' + hm;
  }

  // 会话不分买卖家视角：后端按当前用户算好对方信息放在 receiverNickname / receiverAvatarUrl，
  // 两端 id 是 userAId / userBId（对方 = 不是我的那一端）
  function convOf(x) {
    const type = x.type === 'CS' ? 'CS' : 'SELLER';
    const peerId = x.peerId != null
      ? x.peerId
      : (x.userAId != null && meId != null
        ? (String(x.userAId) === String(meId) ? x.userBId : x.userAId)
        : null);
    return {
      id: String(x.conversationId != null ? x.conversationId : (x.id != null ? x.id : (type === 'CS' ? 'cs' : ''))),
      type,
      peerId,
      name: x.receiverNickname || x.peerName || (type === 'CS' ? '官方客服' : (peerId != null ? '用户 #' + peerId : '未知用户')),
      avatar: x.receiverAvatarUrl || x.peerAvatar || x.avatar || '',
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
    if (item) { externalEntry = false; openChat(item); }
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
    $('chatHeadAvatar').innerHTML = avatarContent(
      item.type === 'CS' ? '' : item.avatar, item.name, item.type === 'CS');
    $('chatHeadAvatar').classList.toggle('cs', item.type === 'CS');
    history.replaceState(null, '', chatUrl(item));

    openThread();
    markRead();
    clearInterval(pollTimer);
    pollTimer = setInterval(pollNew, 5000);
  }

  function closeChat() {
    externalEntry = false;
    current = null;
    clearInterval(pollTimer);
    pollTimer = null;
    chatView.style.display = 'none';
    listView.style.display = 'flex';
    tabbar.style.display = '';
    history.replaceState(null, '', 'message.html');
    loadConversations();
  }

  // 从外部页面带参进入的会话：返回来源页；从会话列表进入的：切回列表
  $('chatBack').addEventListener('click', () => {
    if (!externalEntry) { closeChat(); return; }
    if (history.length > 1) { history.back(); return; }
    const ref = document.referrer;
    if (ref && ref.startsWith(location.origin)) { location.href = ref; return; }
    closeChat();
  });

  async function loadConversations() {
    const [meRes, r] = await Promise.all([api.me(), api.listConversations()]);
    if (meRes.code === 0 && meRes.data) {
      meId = meRes.data.userId;
      meNickname = meRes.data.nickname || '';
      meAvatar = meRes.data.avatarUrl || '';
    }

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
    if (item) { externalEntry = true; openChat(item); }
  }

  const extractList = (data) => Array.isArray(data) ? data : ((data && data.list) || []);
  const msgId = (m) => Number(m.messageId != null ? m.messageId : m.id);

  function fetchThread(opts) {
    return current.type === 'CS'
      ? api.csMessages(opts)
      : api.conversationMessages(current.id, opts);
  }

  // 标记当前会话已读（客服会话的已读接口未定，暂不调用）
  function markRead() {
    if (!current || current.type !== 'SELLER' || !current.id) return;
    api.markConversationRead(current.id);
  }

  // 头像内容：图片 > 客服图标 > 昵称首字
  function avatarContent(url, name, cs) {
    if (url) return '<img src="' + esc(url) + '" alt="">';
    if (cs) return CS_ICON;
    return esc((name || '?').slice(0, 1));
  }

  const isMine = (m) => m.senderId != null && meId != null
    ? String(m.senderId) === String(meId)
    : !!m.fromMe;

  // 已读标识只显示在自己发出的消息上；客服会话暂无已读接口，不显示
  function stateHtml(m, mine) {
    if (!mine || m.isRead == null || (current && current.type === 'CS')) return '';
    const read = m.isRead === true;
    return '<span class="chat-state ' + (read ? 'read' : 'unread') + '">' + (read ? '已读' : '未读') + '</span>';
  }

  function rowHtml(m) {
    // 气泡左右只看 sender：发送者是我 → 右侧
    const mine = isMine(m);
    const peerCs = !!(current && current.type === 'CS');
    const av = mine
      ? '<div class="chat-avatar">' + avatarContent(meAvatar, meNickname, false) + '</div>'
      : '<div class="chat-avatar' + (peerCs ? ' cs' : '') + '">' +
          avatarContent(peerCs ? '' : (current ? current.avatar : ''), current ? current.name : '', peerCs) +
        '</div>';
    const bubble = '<div class="chat-bubble">' + esc(m.content) +
        '<div class="chat-time">' + esc(fmtTime(m.createTime)) + stateHtml(m, mine) + '</div>' +
      '</div>';
    return '<div class="chat-row' + (mine ? ' mine' : '') + '" data-id="' + msgId(m) + '">' +
      (mine ? bubble + av : av + bubble) + '</div>';
  }

  // 首次进入：只取最近一页
  async function openThread() {
    const cid = current.id, ctype = current.type;
    thread.firstId = thread.lastId = null;
    thread.noMore = false;
    thread.loadingOlder = false;
    threadEl.innerHTML = '<div class="chat-empty">加载中…</div>';

    const r = await fetchThread({ size: PAGE });
    if (!current || current.id !== cid || current.type !== ctype) return;
    if (r.code !== 0) {
      threadEl.innerHTML = '<div class="chat-empty">' + esc(r.message || '消息加载失败') + '</div>';
      return;
    }
    const list = extractList(r.data);
    if (!list.length) {
      threadEl.innerHTML = '<div class="chat-empty">暂无消息，发条消息聊聊吧</div>';
      return;
    }
    threadEl.innerHTML = list.map(rowHtml).join('');
    thread.firstId = msgId(list[0]);
    thread.lastId = msgId(list[list.length - 1]);
    thread.noMore = list.length < PAGE;
    threadEl.scrollTop = threadEl.scrollHeight;
  }

  function setRowState(row, read) {
    const stateEl = row.querySelector('.chat-state');
    if (!stateEl) return;
    const text = read ? '已读' : '未读';
    if (stateEl.textContent === text) return;
    stateEl.textContent = text;
    stateEl.className = 'chat-state ' + (read ? 'read' : 'unread');
  }

  // 用最新一页回写自己消息的已读状态；markRead 是一次性全置读，某条已读则更早的也一定已读
  function syncReadStates(page) {
    const states = new Map();
    let minFetchedId = Infinity;
    let readMaxId = 0;
    page.forEach((m) => {
      const mid = msgId(m);
      states.set(mid, m.isRead === true);
      if (mid < minFetchedId) minFetchedId = mid;
      if (isMine(m) && m.isRead === true && mid > readMaxId) readMaxId = mid;
    });
    threadEl.querySelectorAll('.chat-row.mine[data-id]').forEach((row) => {
      const rid = Number(row.dataset.id);
      let read;
      if (states.has(rid)) read = states.get(rid);
      else if (readMaxId && rid < minFetchedId) read = true;
      else return;
      setRowState(row, read);
    });
  }

  // 轮询：拉最近一页——追加新消息，同时回写已有消息的已读状态（afterId 拉不到旧消息的状态变化）
  async function pollNew() {
    if (!current || thread.polling) return;
    if (thread.lastId == null) { await openThread(); return; }

    thread.polling = true;
    const cid = current.id, ctype = current.type;
    const r = await fetchThread({ size: PAGE });
    thread.polling = false;
    if (!current || current.id !== cid || current.type !== ctype) return;
    if (r.code !== 0) return;

    const page = extractList(r.data);
    syncReadStates(page);

    const list = page.filter((m) => msgId(m) > thread.lastId);
    if (!list.length) return;
    const atBottom = threadEl.scrollHeight - threadEl.scrollTop - threadEl.clientHeight < 40;
    const empty = threadEl.querySelector('.chat-empty');
    if (empty) empty.remove();
    threadEl.insertAdjacentHTML('beforeend', list.map(rowHtml).join(''));
    thread.lastId = msgId(list[list.length - 1]);
    if (thread.firstId == null) thread.firstId = msgId(list[0]);
    if (atBottom) threadEl.scrollTop = threadEl.scrollHeight;
    markRead();
  }

  // 上滑到顶：拉 beforeId 之前的一页，插入顶部并保持视口位置
  async function loadOlder() {
    if (!current || thread.loadingOlder || thread.noMore || thread.firstId == null) return;
    thread.loadingOlder = true;
    const cid = current.id, ctype = current.type;
    const r = await fetchThread({ beforeId: thread.firstId, size: PAGE });
    thread.loadingOlder = false;
    if (!current || current.id !== cid || current.type !== ctype) return;
    if (r.code !== 0) { toast(r.message || '历史消息加载失败'); return; }

    const list = extractList(r.data).filter((m) => msgId(m) < thread.firstId);
    if (!list.length) { thread.noMore = true; return; }
    const prevHeight = threadEl.scrollHeight;
    const prevTop = threadEl.scrollTop;
    threadEl.insertAdjacentHTML('afterbegin', list.map(rowHtml).join(''));
    thread.firstId = msgId(list[0]);
    if (list.length < PAGE) thread.noMore = true;
    threadEl.scrollTop = prevTop + (threadEl.scrollHeight - prevHeight);
  }

  threadEl.addEventListener('scroll', () => {
    if (threadEl.scrollTop <= 24) loadOlder();
  });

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
    await pollNew();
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
