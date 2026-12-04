/* ==========================================================
   seller.js —— 卖家主页
   展示卖家信息 + 其在售商品
   依赖后端：GET /products/seller/{sellerId} 只返回该卖家的在售商品
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = {
    grid: $('grid'), empty: $('empty'), count: $('count'),
    sellerName: $('sellerName'), sellerAvatar: $('sellerAvatar'),
    back: $('back'), goHome: $('goHome'),
  };

  const params = new URLSearchParams(location.search);
  const sellerId = params.get('sellerId') || '';
  let seller = params.get('seller') || '';

  el.back.addEventListener('click', () => history.length > 1 ? history.back() : (location.href = 'home.html'));
  el.goHome.addEventListener('click', () => (location.href = 'home.html'));

  if (!sellerId && !seller) {
    el.empty.style.display = 'block';
    el.grid.style.display = 'none';
    return;
  }

  function paintHeader() {
    const name = seller || '卖家';
    el.sellerName.textContent = name;
    el.sellerAvatar.textContent = name.slice(0, 1);
  }
  paintHeader();

  function badgeOf(p) {
    if (p.status === 'SOLD_OUT') return '<span class="badge gray">已售罄</span>';
    if (p.views > 500) return '<span class="badge orange">热门</span>';
    return '';
  }

  function render(items) {
    el.count.textContent = items.length;
    el.grid.style.display = items.length ? '' : 'none';
    el.empty.style.display = items.length ? 'none' : 'block';
    el.grid.innerHTML = items.map((p) => {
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
          <div class="card-meta"><span>${p.categoryText || ''}</span><span>${p.views} 浏览</span></div>
        </div>
      </div>`;
    }).join('');
  }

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
    if (card) location.href = 'product.html?id=' + card.dataset.id;
  });

  (async function load() {
    let page = 1, size = 50, all = [], total = Infinity;
    while (all.length < total && page <= 20) {
      const r = await api.listProducts({
        sellerId: sellerId || undefined,
        page, size,
      });
      if (r.code !== 0) break;
      const list = (r.data && r.data.list) || [];
      all = all.concat(list);
      total = (r.data && r.data.total != null) ? r.data.total : all.length;
      if (!list.length) break;
      page++;
    }

    // 兼容旧链接：没有 sellerId 时按昵称兜底过滤
    if (!sellerId && seller) {
      all = all.filter((p) => p.seller === seller);
    }

    const onlyOnSale = all.filter((p) => p.status === 'PUBLISHED' || p.status === 'SOLD_OUT');
    if (!seller && onlyOnSale.length) {
      seller = onlyOnSale[0].seller || '';
      paintHeader();
    }
    await api.fav.load();
    render(onlyOnSale);
  })();
})();
