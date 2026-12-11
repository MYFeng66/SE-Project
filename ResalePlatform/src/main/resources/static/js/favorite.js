/* ==========================================================
   favorite.js —— 我的收藏
   收藏关系与商品数据均来自后端：
     GET /products/favorite        收藏列表（含商品卡片字段）
     POST /products/favorite/{id}  添加/取消收藏（后端切换）
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = {
    favList: $('favList'), favEmpty: $('favEmpty'), goHome: $('goHome'),
    back: $('back'), toast: $('toast'),
  };

  function toast(msg, ms) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), ms || 2000);
  }

  async function load() {
    el.favEmpty.style.display = 'none';
    el.favList.innerHTML = '<div class="empty" style="padding:30px 0"><p>加载中…</p></div>';

    const res = await api.fav.list();
    if (res.code !== 0) {
      el.favList.innerHTML = '';
      el.favEmpty.style.display = 'block';
      const p = el.favEmpty.querySelector('p');
      if (p) p.textContent = res.message || '收藏加载失败';
      return;
    }
    render(res.data || []);
  }

  function render(items) {
    el.favEmpty.style.display = items.length ? 'none' : 'block';
    el.favList.innerHTML = items.map((p) => `
      <div class="row-card" data-id="${p.id}">
        <div class="cart-row">
          <div class="row-thumb" style="width:72px;height:72px;font-size:24px">
            ${p.cover ? `<img src="${p.cover}" alt="">` : '📦'}
          </div>
          <div class="cart-info">
            <div class="row-title">${p.title}</div>
            <div class="row-sub">
              <span>${p.categoryText || ''}</span>
              <span>${p.status === 'PUBLISHED' ? '' : p.status === 'SOLD_OUT' ? '已售罄' : p.status === 'OFFLINE' ? '已下架' : '待审核'}</span>
            </div>
            <div style="display:flex;align-items:center;gap:10px">
              <div class="row-price">¥${p.price}</div>
              <button class="btn-s" style="margin-left:auto" data-unfav="${p.id}">取消收藏</button>
            </div>
          </div>
        </div>
      </div>`).join('');
  }

  el.favList.addEventListener('click', async (e) => {
    const unfav = e.target.closest('[data-unfav]');
    if (unfav) {
      unfav.disabled = true;
      const r = await api.fav.remove(unfav.dataset.unfav);
      if (r.code !== 0) {
        unfav.disabled = false;
        toast(r.message || '取消失败');
        return;
      }
      toast('已取消收藏');
      load();
      return;
    }
    const card = e.target.closest('.row-card');
    if (card) location.href = 'product.html?id=' + card.dataset.id + '&back=favorite.html';
  });

  // 返回键定级：收藏页挂在个人中心下
  el.back.addEventListener('click', () => (location.href = 'me.html'));
  el.goHome.addEventListener('click', () => (location.href = 'home.html'));

  load();
})();
