/* ==========================================================
   unread.js —— 汇总会话未读数，显示在「消息」tab 红点
   进入页面拉一次，之后每 10 秒刷新；未读清零时红点消失
   依赖：GET /messages/conversations（已有 unread 字段）
   ========================================================== */
(function () {
  'use strict';

  const link = document.querySelector('.tabbar a[href="message.html"]');
  if (!link || !api.session.token()) return;

  let badge = null;

  function paint(total) {
    if (!total) {
      if (badge) { badge.remove(); badge = null; }
      return;
    }
    if (!badge) {
      badge = document.createElement('span');
      badge.className = 'tab-badge';
      link.appendChild(badge);
    }
    const text = total > 99 ? '99+' : String(total);
    if (badge.textContent !== text) badge.textContent = text;
  }

  async function refresh() {
    const r = await api.listConversations();
    if (r.code !== 0) return;
    const list = Array.isArray(r.data) ? r.data : [];
    paint(list.reduce((sum, c) => sum + (Number(c.unread) || 0), 0));
  }

  refresh();
  setInterval(refresh, 10000);
})();
