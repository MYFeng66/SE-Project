/* ==========================================================
   seller.js —— 卖家主页
   展示卖家资料 + 其在售商品；支持联系商家 / 举报商家
   依赖后端：
     GET  /products/seller/{sellerId}               该卖家在售商品（已有）
     GET  /users/{id}                               公开卖家资料（新接口，见契约）
     POST /messages/conversations?receiverId=       发起会话（已有）
     POST /reports { targetType: "USER" }           举报用户（已有）
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = {
    grid: $('grid'), empty: $('empty'), count: $('count'),
    sellerName: $('sellerName'), sellerAvatar: $('sellerAvatar'),
    actions: $('sellerActions'), btnContact: $('btnContact'), btnReportSeller: $('btnReportSeller'),
    back: $('back'), goHome: $('goHome'),
    toast: $('toast'), mask: $('mask'), modal: $('modal'),
  };

  const params = new URLSearchParams(location.search);
  const sellerId = /^\d+$/.test(params.get('sellerId') || '') ? params.get('sellerId') : '';
  let seller = params.get('seller') || '';
  let sellerAvatarUrl = '';
  let meId = null;

  function toast(msg, ms) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), ms || 2000);
  }

  function openModal(html) {
    el.modal.innerHTML = html;
    el.mask.classList.add('show');
  }
  function closeModal() { el.mask.classList.remove('show'); }
  el.mask.addEventListener('click', (e) => { if (e.target === el.mask) closeModal(); });

  // 返回键定级：优先按入口传入的 back 参数回到上一层（通常是商品详情），缺省回首页
  el.back.addEventListener('click', () => {
    const b = new URLSearchParams(location.search).get('back');
    location.href = b && /^[a-z]+\.html(\?[^\s]*)?$/.test(b) ? b : 'home.html';
  });
  el.goHome.addEventListener('click', () => (location.href = 'home.html'));

  if (!sellerId && !seller) {
    el.empty.style.display = 'block';
    el.grid.style.display = 'none';
    return;
  }

  /* 有头像显示图片；无头像或加载失败时保留昵称首字 */
  function paintHeader() {
    const name = seller || '卖家';
    el.sellerName.textContent = name;
    el.sellerAvatar.textContent = name.slice(0, 1);
    if (!sellerAvatarUrl) return;
    const img = new Image();
    img.alt = '';
    img.onload = () => {
      el.sellerAvatar.textContent = '';
      el.sellerAvatar.appendChild(img);
    };
    img.src = sellerAvatarUrl;
  }

  const isSelf = () => meId != null && String(meId) === String(sellerId);

  function paintActions() {
    el.actions.style.display = sellerId && !isSelf() ? 'flex' : 'none';
  }

  async function loadProfile() {
    const [meRes, userRes] = await Promise.all([
      api.session.token() ? api.me() : Promise.resolve({ code: -1 }),
      sellerId ? api.getUser(sellerId) : Promise.resolve({ code: -1 }),
    ]);
    if (meRes.code === 0 && meRes.data) meId = meRes.data.userId;
    if (userRes.code === 0 && userRes.data) {
      const u = userRes.data;
      seller = u.nickname || seller;
      sellerAvatarUrl = u.avatarUrl || '';
    }
    paintHeader();
    paintActions();
  }

  paintHeader();

  /* ---------- 联系商家：复用发起会话接口 ---------- */
  let contacting = false;
  el.btnContact.addEventListener('click', async () => {
    if (!sellerId || contacting) return;
    if (!api.session.token()) {
      location.href = 'login.html?next=' + encodeURIComponent('seller.html' + location.search);
      return;
    }
    contacting = true;
    const r = await api.openConversation(Number(sellerId));
    contacting = false;
    if (r.code !== 0) { toast(r.message || '发起会话失败'); return; }

    const cid = r.data && (r.data.conversationId != null ? r.data.conversationId : r.data.id);
    if (cid == null) { toast('发起会话失败：返回数据缺少会话 id'); return; }
    location.href = 'message.html?type=SELLER' +
      '&conversationId=' + encodeURIComponent(cid) +
      '&peerName=' + encodeURIComponent(seller || '卖家');
  });

  /* ---------- 举报商家：复用 POST /reports，targetType=USER ---------- */
  const REPORT_REASONS = ['虚假信息', '欺诈行为', '恶意骚扰', '违禁品交易', '其他理由'];
  el.btnReportSeller.addEventListener('click', () => {
    if (!sellerId) return;
    if (!api.session.token()) {
      location.href = 'login.html?next=' + encodeURIComponent('seller.html' + location.search);
      return;
    }
    openModal(`
      <h3>举报该商家</h3>
      <p>请选择举报理由，管理员会尽快处理。</p>
      <div class="sheet-list" id="reasons">
        ${REPORT_REASONS.map((r) => `<div class="sheet-item" data-r="${r}"><span>${r}</span><span>›</span></div>`).join('')}
      </div>
      <div class="modal-foot" style="margin-top:18px">
        <button class="btn btn-ghost" id="mCancel">取消</button>
      </div>`);
    $('mCancel').onclick = closeModal;
    document.querySelectorAll('#reasons .sheet-item').forEach((n) => {
      n.onclick = async () => {
        const res = await api.report('USER', sellerId, n.dataset.r);
        closeModal();
        toast(res.code === 0 ? '举报已提交，管理员会尽快处理' : res.message);
      };
    });
  });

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
    if (card) location.href = 'product.html?id=' + card.dataset.id +
      '&back=' + encodeURIComponent('seller.html' + location.search);
  });

  (async function load() {
    await loadProfile();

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
