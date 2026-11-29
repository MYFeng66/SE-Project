/* ==========================================================
   desk.js —— 界面10 客服工作台（桌面 1440×900）
   覆盖需求：REQ-029 客服回复用户请求 / 可联系管理员 / 无权下架
             REQ-025 退款转派管理员裁决
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = { chat: $('chat'), reply: $('reply'), btnSend: $('btnSend'), toast: $('toast') };

  function toast(msg, ms) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), ms || 2200);
  }

  /* ---------- 发送回复 ---------- */
  function send() {
    const text = el.reply.value.trim();
    if (!text) { toast('请先输入回复内容'); return; }

    const wrap = document.createElement('div');
    wrap.className = 'msg me';
    wrap.innerHTML = `<div class="bubble"></div><div class="av">客</div>`;
    wrap.querySelector('.bubble').textContent = text;
    el.chat.appendChild(wrap);
    el.chat.scrollTop = el.chat.scrollHeight;

    el.reply.value = '';
    toast('已回复用户');
  }

  el.btnSend.addEventListener('click', send);
  el.reply.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); send(); }
  });

  /* ---------- 快捷回复 ---------- */
  document.querySelectorAll('.quick button').forEach((b) => {
    b.addEventListener('click', () => {
      el.reply.value = b.textContent;
      el.reply.focus();
    });
  });

  /* ---------- 转派 / 结单 ---------- */
  $('btnForward').addEventListener('click', () => {
    // REQ-029：客服无权下架/裁决，只能转派
    toast('已转派给管理员处理（客服无最终裁决权）');
    const wrap = document.createElement('div');
    wrap.className = 'chat-tip';
    wrap.textContent = '已转派管理员 · 等待裁决';
    el.chat.appendChild(wrap);
    el.chat.scrollTop = el.chat.scrollHeight;
  });

  $('btnDone').addEventListener('click', () => toast('工单已标记为已处理（已写操作日志）'));

  $('btnViewOrder').addEventListener('click', () => toast('（演示）打开订单 O20261026001 详情（只读）'));

  /* ---------- 工单切换 ---------- */
  document.querySelectorAll('.side-item[data-t]').forEach((b) => {
    b.addEventListener('click', () => {
      document.querySelectorAll('.side-item[data-t]').forEach((x) => x.classList.toggle('on', x === b));
      toast('（演示）切换到工单 #' + b.dataset.t);
    });
  });
})();
