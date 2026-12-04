/* ==========================================================
   home.js —— 界面2 首页与搜索
   覆盖需求：REQ-012 关键词/分类/价格/状态查询 + 4 种排序、
             REQ-013 售罄拦截（卡片上标"已售罄"）
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = {
    kw: $('kw'), clearKw: $('clearKw'),
    chips: $('chips'), grid: $('grid'), empty: $('empty'), resetEmpty: $('resetEmpty'),
  };

  const CATS = [
    { key: '', label: '全部' },
    { key: 'TEXTBOOK', label: '教材教辅' },
    { key: 'ELECTRONICS', label: '电子设备' },
    { key: 'DAILY_GOODS', label: '生活用品' },
    { key: 'BIKE', label: '自行车与代步' },
    { key: 'CLOTHING', label: '衣物鞋帽' },
    { key: 'SPORTS', label: '运动器材' },
    { key: 'INSTRUMENT', label: '乐器' },
    { key: 'OTHER', label: '其他' },
  ];

  const state = { keyword: '', category: '', sort: 'NEWEST', minPrice: NaN, maxPrice: NaN };

  /* ---------- 8 大类 ---------- */
  el.chips.innerHTML = CATS.map(
    (c, i) => `<button class="chip${i === 0 ? ' active' : ''}" data-cat="${c.key}">${c.label}</button>`
  ).join('');

  el.chips.addEventListener('click', (e) => {
    const btn = e.target.closest('.chip');
    if (!btn) return;
    state.category = btn.dataset.cat;
    [...el.chips.children].forEach((b) => b.classList.toggle('active', b === btn));
    render();
  });

  /* ---------- 排序 ---------- */
  document.querySelectorAll('.filter-btn[data-sort]').forEach((btn) => {
    btn.addEventListener('click', () => {
      state.sort = btn.dataset.sort;
      document.querySelectorAll('.filter-btn[data-sort]').forEach((b) => b.classList.toggle('active', b === btn));
      render();
    });
  });

  /* ---------- 关键词 ---------- */
  let timer = null;
  el.kw.addEventListener('input', () => {
    el.clearKw.classList.toggle('show', el.kw.value.length > 0);
    clearTimeout(timer);
    timer = setTimeout(() => { state.keyword = el.kw.value; render(); }, 200);
  });
  el.clearKw.addEventListener('click', () => {
    el.kw.value = ''; state.keyword = '';
    el.clearKw.classList.remove('show');
    render();
  });

  /* ---------- 价格区间 ---------- */
  ['minPrice', 'maxPrice'].forEach((id) => {
    $(id).addEventListener('input', () => {
      state.minPrice = parseFloat($('minPrice').value);
      state.maxPrice = parseFloat($('maxPrice').value);
      render();
    });
  });

  /* ---------- 渲染 ---------- */
  function badgeOf(p) {
    if (p.status === 'SOLD_OUT') return '<span class="badge gray">已售罄</span>';
    if (p.views > 500) return '<span class="badge orange">热门</span>';
    return '';
  }

  async function render() {
    const res = await api.listProducts(state);
    if (res.code !== 0) {
      el.grid.innerHTML = '';
      el.grid.style.display = 'none';
      el.empty.style.display = 'block';
      const et = document.getElementById('emptyText');
      if (et) et.textContent = res.message || '加载失败，请稍后重试';
      return;
    }
    const list = (res.data && res.data.list) || [];
    await api.fav.load();

    el.grid.innerHTML = list.map((p) => {
      const fav = api.fav.has(p.id);
      return `
      <div class="card" data-id="${p.id}">
        <div class="thumb">
          ${p.cover
            ? `<img src="${p.cover}" alt="">`
            : `<span class="thumb-ph">${p.categoryText || '闲置'}</span>`}
          ${badgeOf(p)}
          <button class="fav-heart${fav ? ' on' : ''}" type="button" data-fav="${p.id}" aria-label="收藏">
            <svg viewBox="0 0 24 24" fill="${fav ? 'currentColor' : 'none'}" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 20s-7-4.6-7-9.4A4 4 0 0 1 12 7a4 4 0 0 1 7 3.6C19 15.4 12 20 12 20z"></path></svg>
          </button>
        </div>
        <div class="card-body">
          <div class="card-title">${p.title}</div>
          <div class="card-price"><small>¥</small>${p.price}</div>
          <div class="card-meta">
            <span>${p.categoryText || ''}</span>
            <span>${p.views} 浏览</span>
          </div>
        </div>
      </div>
    `}).join('');

    el.grid.style.display = list.length ? '' : 'none';
    el.empty.style.display = list.length ? 'none' : 'block';
  }

  /* ---------- 点卡片跳详情；点爱心收藏 ---------- */
  el.grid.addEventListener('click', async (e) => {
    const favBtn = e.target.closest('[data-fav]');
    if (favBtn) {
      e.stopPropagation();
      favBtn.disabled = true;
      const r = await api.fav.toggle(favBtn.dataset.fav);
      favBtn.disabled = false;
      if (r.code !== 0) return;
      favBtn.classList.toggle('on', r.on);
      favBtn.querySelector('svg').setAttribute('fill', r.on ? 'currentColor' : 'none');
      return;
    }
    const card = e.target.closest('.card');
    if (!card) return;
    location.href = 'product.html?id=' + card.dataset.id;
  });

  el.resetEmpty.addEventListener('click', () => {
    el.kw.value = ''; state.keyword = ''; state.category = '';
    state.minPrice = NaN; state.maxPrice = NaN;
    $('minPrice').value = ''; $('maxPrice').value = '';
    el.clearKw.classList.remove('show');
    [...el.chips.children].forEach((b, i) => b.classList.toggle('active', i === 0));
    render();
  });

  /* ---------- 截图辅助：#empty 演示空态 ---------- */
  if (location.hash.indexOf('empty') >= 0) {
    state.keyword = 'zzzz';
    el.kw.value = 'zzzz';
  }

  render();
})();
