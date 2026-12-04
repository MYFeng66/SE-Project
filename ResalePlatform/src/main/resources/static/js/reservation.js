/* ==========================================================
   reservation.js —— 我的预约（买家视角）
   列表：GET /reservations/mine?status=
   取消：DELETE /reservations/{id}
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = {
    chips: $('chips'), resvList: $('resvList'), resvEmpty: $('resvEmpty'),
    goHome: $('goHome'), back: $('back'), toast: $('toast'),
    mask: $('mask'), modal: $('modal'),
  };

  // WAITING / CONFIRMED / CANCELLED / CLOSED
  const STATUS = {
    WAITING:   { text: '等待卖家确认', cls: 'orange' },
    CONFIRMED: { text: '已确认 · 待付款', cls: 'green' },
    CANCELLED: { text: '已取消', cls: 'gray' },
    CLOSED:    { text: '已关闭', cls: 'gray' },
  };
  const TABS = [
    { key: '', label: '全部' },
    { key: 'WAITING', label: '等待确认' },
    { key: 'CONFIRMED', label: '已确认' },
    { key: 'CANCELLED', label: '已取消' },
    { key: 'CLOSED', label: '已关闭' },
  ];

  let current = '';
  let cache = [];

  function toast(msg, ms) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), ms || 2000);
  }
  function openModal(html) { el.modal.innerHTML = html; el.mask.classList.add('show'); }
  function closeModal() { el.mask.classList.remove('show'); }
  el.mask.addEventListener('click', (e) => { if (e.target === el.mask) closeModal(); });

  el.chips.innerHTML = TABS.map(
    (t, i) => `<button class="chip${i === 0 ? ' active' : ''}" data-status="${t.key}">${t.label}</button>`
  ).join('');
  el.chips.addEventListener('click', (e) => {
    const btn = e.target.closest('.chip');
    if (!btn) return;
    current = btn.dataset.status;
    [...el.chips.children].forEach((b) => b.classList.toggle('active', b === btn));
    load();
  });

  /* ---------- 鼠标按住拖动横向滑动（桌面端） ---------- */
  (function dragScroll(node) {
    let down = false, moved = false, startX = 0, startLeft = 0;
    node.addEventListener('mousedown', (e) => {
      down = true; moved = false;
      startX = e.pageX; startLeft = node.scrollLeft;
      node.classList.add('dragging');
    });
    window.addEventListener('mousemove', (e) => {
      if (!down) return;
      const dx = e.pageX - startX;
      if (Math.abs(dx) > 4) moved = true;
      node.scrollLeft = startLeft - dx;
    });
    window.addEventListener('mouseup', () => {
      if (!down) return;
      down = false;
      node.classList.remove('dragging');
    });
    // 拖动结束后不触发 chip 的点击切换
    node.addEventListener('click', (e) => {
      if (moved) { e.stopPropagation(); e.preventDefault(); moved = false; }
    }, true);
    node.addEventListener('mouseleave', () => { down = false; node.classList.remove('dragging'); });
  })(el.chips);

  async function load() {
    el.resvList.innerHTML = '<div class="empty" style="padding:30px 0"><p>加载中…</p></div>';
    const res = await api.myReservations(current);
    if (res.code !== 0) {
      el.resvEmpty.style.display = 'block';
      el.resvList.innerHTML = '';
      toast(res.message || '加载失败');
      return;
    }
    cache = (res.data && res.data.list) || [];
    render();
  }

  function render() {
    el.resvEmpty.style.display = cache.length ? 'none' : 'block';
    if (!cache.length) { el.resvList.innerHTML = ''; return; }

    el.resvList.innerHTML = cache.map((r) => {
      const s = STATUS[r.status] || { text: r.status, cls: 'gray' };
      const canCancel = r.status === 'WAITING';
      return `
      <div class="row-card">
        <div class="cart-row">
          <div class="row-thumb" style="width:72px;height:72px;font-size:24px">📦</div>
          <div class="cart-info">
            <div class="row-title">${r.title || '商品 #' + r.productId}</div>
            <div class="row-sub">
              <span class="badge ${s.cls}">${s.text}</span>
              <span>预约于 ${r.createTime || '—'}</span>
            </div>
            <div style="display:flex;align-items:flex-end;gap:10px">
              <div class="row-price">¥${r.price != null ? r.price : '—'}</div>
              <div style="margin-left:auto;display:flex;gap:8px">
                ${canCancel ? `<button class="btn-s" data-cancel="${r.reservationId}">取消预约</button>` : ''}
                <button class="btn-s" data-view="${r.productId}">查看商品</button>
              </div>
            </div>
            ${r.closeReason ? `<div class="row-sub" style="margin-top:6px"><span>关闭原因：${r.closeReason}</span></div>` : ''}
          </div>
        </div>
      </div>`;
    }).join('');

    el.resvList.querySelectorAll('[data-cancel]').forEach((b) => {
      b.onclick = () => confirmCancel(b.dataset.cancel);
    });
    el.resvList.querySelectorAll('[data-view]').forEach((b) => {
      b.onclick = () => (location.href = 'product.html?id=' + b.dataset.view);
    });
  }

  function confirmCancel(id) {
    openModal(`
      <h3>取消预约</h3>
      <p>取消后需可重新发起预约，确定取消吗？</p>
      <div class="modal-foot">
        <button class="btn btn-ghost" id="mCancel">再想想</button>
        <button class="btn" id="mOk">确定取消</button>
      </div>`);
    $('mCancel').onclick = closeModal;
    $('mOk').onclick = async () => {
      closeModal();
      const res = await api.cancelReservation(id);
      if (res.code !== 0) { toast(res.message); return; }
      toast('已取消预约');
      load();
    };
  }

  el.back.addEventListener('click', () => history.length > 1 ? history.back() : (location.href = 'me.html'));
  el.goHome.addEventListener('click', () => (location.href = 'home.html'));

  load();
})();
