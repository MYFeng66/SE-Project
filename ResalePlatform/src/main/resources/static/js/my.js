/* ==========================================================
   my.js —— 界面5 我的商品与预约管理（真实接口）
   数据来源：GET /products/mine、GET /reservations/received
   操作接口：POST /products/{id}/submit|soldout|offline|reonline
             DELETE /products/{id}
             POST /reservations/{id}/confirm、/reject
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = {
    seg: $('seg'), tabs: $('tabs'), list: $('list'), empty: $('empty'),
    emptyText: $('emptyText'), emptySub: $('emptySub'), emptyBtn: $('emptyBtn'),
    btnPublish: $('btnPublish'), toast: $('toast'), mask: $('mask'), modal: $('modal'),
  };

  let view = 'products';        // products | reserved
  let current = 'PUBLISHED';    // 商品视图下的状态 tab
  let myAll = [];               // 我的全部商品
  let received = [];            // 我收到的预约
  let loading = false;

  const TABS = [
    { key: 'PUBLISHED', label: '已发布' },
    { key: 'PENDING',   label: '待审核' },
    { key: 'DRAFT',     label: '草稿' },
    { key: 'SOLD_OUT',  label: '已售罄' },
    { key: 'OFFLINE',   label: '已下架' },
  ];

  // 与商品状态图对应的可用操作
  const ACTIONS = {
    DRAFT:     [{ k: 'edit', t: '编辑' }, { k: 'del', t: '删除' }, { k: 'submit', t: '提交审核', primary: true }],
    PENDING:   [{ k: 'wait', t: '审核中' }],
    PUBLISHED: [{ k: 'offline', t: '下架' }, { k: 'soldout', t: '置为售罄', primary: true }],
    SOLD_OUT:  [{ k: 'offline', t: '下架' }, { k: 'reonline', t: '重新上架', primary: true }],
    OFFLINE:   [{ k: 'del', t: '删除' }, { k: 'reonline', t: '重新上架', primary: true }],
  };

  const STATUS_TEXT = {
    DRAFT: '草稿', PENDING: '待审核', PUBLISHED: '已发布',
    SOLD_OUT: '已售罄', OFFLINE: '已下架', DELETED: '已删除',
  };

  /* ---------- 工具 ---------- */
  function toast(msg, ms) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), ms || 2200);
  }
  function openModal(html) { el.modal.innerHTML = html; el.mask.classList.add('show'); }
  function closeModal() { el.mask.classList.remove('show'); }
  el.mask.addEventListener('click', (e) => { if (e.target === el.mask) closeModal(); });

  function toLogin() {
    location.replace('login.html?next=' + encodeURIComponent('my.html'));
  }

  /* ---------- 数据加载 ---------- */
  async function load() {
        loading = true;
    const [mp, rv] = await Promise.all([
      api.myProducts(),
      api.listReceivedReservations(),
    ]);
    loading = false;

    if (mp.code !== 0) {
      toast(mp.message || '加载失败');
      if (/登录|过期/.test(mp.message || '')) toLogin();
      return;
    }
    myAll = (mp.data || []).map((p) => ({
      id: p.productId,
      title: p.title,
      price: p.price,
      views: p.viewCount || 0,
      status: p.status,
      rejectReason: p.rejectReason,
      cover: p.cover,
    }));
    received = rv.code === 0 ? (rv.data.list || []) : [];

    renderTabs();
    render();
  }

  /* ---------- 一级切换 ---------- */
  el.seg.addEventListener('click', (e) => {
    const btn = e.target.closest('button[data-view]');
    if (!btn) return;
    view = btn.dataset.view;
    [...el.seg.children].forEach((b) => b.classList.toggle('active', b === btn));
    render();
  });

  /* ---------- 状态 tabs ---------- */
  function renderTabs() {
    const counts = {};
    TABS.forEach((t) => { counts[t.key] = myAll.filter((p) => p.status === t.key).length; });

    el.tabs.innerHTML = TABS.map((t) => `
      <button class="tab${t.key === current ? ' on' : ''}" data-key="${t.key}">
        ${t.label}${counts[t.key] ? `<span class="count">${counts[t.key]}</span>` : ''}
      </button>`).join('');

    const waiting = received.filter((r) => r.status === 'WAITING').length;
    const rc = $('rsvCount');
    if (rc) rc.textContent = waiting ? ' ' + waiting : '';
  }

  el.tabs.addEventListener('click', (e) => {
    const btn = e.target.closest('.tab');
    if (!btn) return;
    current = btn.dataset.key;
    renderTabs();
    render();
  });

  /* ---------- 卡片 ---------- */
  function productCard(p) {
    const acts = ACTIONS[p.status] || [];
    const badge = { DRAFT: 'gray', PENDING: 'orange', PUBLISHED: 'purple', SOLD_OUT: 'gray', OFFLINE: 'gray' }[p.status];
    return `
      <div class="row-card">
        <div class="row-main">
          <div class="row-thumb">${p.cover ? `<img src="${p.cover}" alt="">` : '📦'}</div>
          <div class="row-info">
            <div class="row-title">${p.title}</div>
            <div class="row-sub">
              <span class="badge ${badge}">${STATUS_TEXT[p.status] || p.status}</span>
              <span>${p.views} 浏览</span>
            </div>
            <div class="row-price">¥${p.price}</div>
          </div>
        </div>
        ${p.rejectReason ? `<div class="reason"><b>驳回原因：</b>${p.rejectReason}</div>` : ''}
        ${acts.length ? `<div class="row-actions">
          ${acts.map((a) => `<button class="btn-s${a.primary ? ' primary' : ''}" data-act="${a.k}" data-id="${p.id}">${a.t}</button>`).join('')}
        </div>` : ''}
      </div>`;
  }

  function reservationCard(r) {
    const badge = r.status === 'WAITING'
      ? '<span class="badge purple">待确认</span>'
      : r.status === 'CONFIRMED'
        ? '<span class="badge green">已确认</span>'
        : `<span class="badge gray">${r.status === 'CANCELLED' ? '已取消' : '已关闭'}</span>`;
    return `
      <div class="row-card">
        <div class="rsv-row">
          <div class="rsv-avatar">${(r.buyer || '?').slice(0, 1)}</div>
          <div class="rsv-info">
            <div class="rsv-name">${r.buyer || '买家'}</div>
            <div class="rsv-meta">预约时间 ${r.time || ''}</div>
          </div>
          ${badge}
        </div>
        <div class="rsv-product"><span>${r.productTitle || ''}</span></div>
        ${r.status === 'WAITING'
          ? `<div class="row-actions">
               <button class="btn-s" data-rsv-reject="${r.id}">婉拒</button>
               <button class="btn-s primary" data-rsv-ok="${r.id}">确认预约</button>
             </div>`
          : `<div class="row-actions"><button class="btn-s" disabled style="opacity:.55">${
              r.status === 'CONFIRMED' ? '已生成订单' : '已结束'
            }</button></div>`}
      </div>`;
  }

  /* ---------- 渲染 ---------- */
  function render() {
    el.tabs.style.display = view === 'reserved' ? 'none' : 'flex';

    let list = [];
    if (view === 'reserved') {
      list = received;
      el.list.innerHTML = list.map(reservationCard).join('');
      el.emptyText.textContent = '还没有人预约';
      el.emptySub.textContent = '优化标题和图片，更容易收到意向';
      el.emptyBtn.style.display = 'none';
    } else {
      list = myAll.filter((p) => p.status === current);
      el.list.innerHTML = list.map(productCard).join('');
      const T = {
        DRAFT: ['草稿箱是空的', '把没想好的商品先存成草稿'],
        PENDING: ['没有待审核商品', '提交审核后在这里查看进度'],
        PUBLISHED: ['没有在售商品', '发布一件闲置，让它找到新主人'],
        SOLD_OUT: ['没有售罄商品', '卖完后记得手动置为售罄'],
        OFFLINE: ['没有已下架商品', '重新上架需要再次审核'],
      }[current] || ['暂无数据', ''];
      el.emptyText.textContent = T[0];
      el.emptySub.textContent = T[1];
      el.emptyBtn.style.display = 'inline-block';
    }
    el.empty.style.display = list.length ? 'none' : 'block';
  }

  /* ---------- 商品操作 ---------- */
  el.list.addEventListener('click', async (e) => {
    const btn = e.target.closest('button[data-act]');

    if (btn) {
      const id = btn.dataset.id;
      const act = btn.dataset.act;

      if (act === 'wait') { toast('审核中，请耐心等待结果'); return; }

      if (act === 'edit') { location.href = 'publish.html#edit&id=' + id; return; }

      if (act === 'del') {
        openModal(`<h3>删除商品</h3><p>删除后不可恢复，确定删除吗？</p>
          <div class="modal-foot"><button class="btn btn-ghost" id="mC">取消</button><button class="btn" id="mOk">删除</button></div>`);
        $('mC').onclick = closeModal;
        $('mOk').onclick = async () => {
          closeModal();
          const res = await api.deleteProduct(id);
          if (res.code === 0) { toast('已删除'); await load(); } else { toast(res.message); }
        };
        return;
      }

      if (act === 'withdraw') { toast('审核中暂不支持撤回，可等审核结果'); return; }

      const res = await api.setProductStatus(id, act);
      if (res.code !== 0) { toast(res.message); return; }
      const MSG = {
        submit: '已提交审核',
        soldout: '已置为售罄，买家将无法预约',
        offline: '已下架，相关预约与待付款订单已取消',
        reonline: '已重新提交审核',
      };
      toast(MSG[act] || '操作成功');
      await load();
      return;
    }

    /* 确认预约 → 生成待付款订单 */
    const ok = e.target.closest('button[data-rsv-ok]');
    if (ok) {
      const id = ok.dataset.rsvOk;
      openModal(`<h3>确认预约</h3>
        <p>确认后将<b>生成一笔待付款订单</b>，买家付款后即可发货。</p>
        <div class="modal-foot"><button class="btn btn-ghost" id="mC">取消</button><button class="btn" id="mOk">确认</button></div>`);
      $('mC').onclick = closeModal;
      $('mOk').onclick = async () => {
        closeModal();
        const res = await api.confirmReservation(id);
        if (res.code !== 0) { toast(res.message); return; }
        openModal(`<h3>已生成订单</h3>
          <p>订单号 <b>${res.data.orderNo}</b>，状态「待付款」。已通知买家付款。</p>
          <div class="modal-foot"><button class="btn" id="mGo">查看订单</button></div>`);
        $('mGo').onclick = () => (location.href = 'order.html?no=' + res.data.orderNo);
        await load();
      };
      return;
    }

    const rj = e.target.closest('button[data-rsv-reject]');
    if (rj) {
      const id = rj.dataset.rsvReject;
      const res = await api.rejectReservation(id, '卖家婉拒');
      if (res.code === 0) { toast('已婉拒该预约'); await load(); } else { toast(res.message); }
    }
  });

  /* ---------- 顶部发布 ---------- */
  el.btnPublish.addEventListener('click', () => (location.href = 'publish.html'));
  el.emptyBtn.addEventListener('click', () => (location.href = 'publish.html'));

  /* ---------- 截图辅助 ---------- */
  const hash = location.hash || '';
  const m = hash.match(/tab=(\w+)/);
  if (m) current = m[1];
  if (hash.indexOf('rsv') >= 0) {
    view = 'reserved';
    [...el.seg.children].forEach((b) => b.classList.toggle('active', b.dataset.view === 'reserved'));
  }

  load();
})();
