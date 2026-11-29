/* ==========================================================
   product.js —— 界面3 商品详情与预约
   覆盖需求：REQ-014 发起预约 / REQ-016 重复预约拦截 / REQ-018 售罄与不存在
             REQ-013 售罄不可买 / REQ-035 待审核不可预约 / REQ-039 举报
   ========================================================== */
(async function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = {
    headTitle: $('headTitle'), slideMain: $('slideMain'), gallery: $('gallery'),
    price: $('price'), priceOrigin: $('priceOrigin'), title: $('title'),
    category: $('category'), views: $('views'), statusBadge: $('statusBadge'),
    notice: $('notice'), sellerAvatar: $('sellerAvatar'), sellerName: $('sellerName'),
    btnReserve: $('btnReserve'), btnReport: $('btnReport'), btnFav: $('btnFav'),
    back: $('back'), toast: $('toast'), mask: $('mask'), modal: $('modal'),
  };

  // 支持 ?id=1001，也支持 #soldout / #missing / #pending 快速演示
  const params = new URLSearchParams(location.search);
  const hash = location.hash || '';
  let id = params.get('id');
  if (hash.indexOf('soldout') >= 0) id = '1008';
  if (hash.indexOf('pending') >= 0) id = '1011';
  if (hash.indexOf('missing') >= 0) id = '9999';
  if (!id) id = '1001';

  const BADGE = {
    PUBLISHED: { text: '在售', cls: 'purple' },
    SOLD_OUT:  { text: '已售罄', cls: 'gray' },
    OFFLINE:   { text: '已下架', cls: 'gray' },
    PENDING:   { text: '待审核', cls: 'orange' },
  };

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

  /* ---------- 渲染：不存在（REQ-018） ---------- */
  function renderMissing() {
    document.querySelector('.scroll').innerHTML = `
      <div class="empty">
        <div class="ico">🗂️</div>
        <p>没有该商品</p>
        <span>商品可能已被删除或链接失效</span>
        <button class="btn" id="goHome" type="button">返回首页</button>
      </div>`;
    el.btnReserve.classList.add('btn-disabled');
    el.btnReserve.textContent = '不可预约';
    el.btnReport.style.display = 'none';
    $('goHome').onclick = () => (location.href = 'home.html');
    el.headTitle.textContent = '商品详情';
  }

  /* ---------- 渲染：正常 ---------- */
  function render(p) {
    el.headTitle.textContent = '商品详情';
    el.slideMain.textContent = p.emoji;
    el.price.textContent = p.price;
    el.priceOrigin.textContent = '¥' + Math.round(p.price * 1.6);
    el.title.textContent = p.title;
    el.category.textContent = p.categoryText;
    el.views.textContent = p.views + ' 浏览';
    el.sellerName.textContent = p.seller;
    el.sellerAvatar.textContent = p.seller.slice(0, 1);

    const b = BADGE[p.status] || BADGE.PUBLISHED;
    el.statusBadge.textContent = b.text;
    el.statusBadge.className = 'badge ' + b.cls;

    // ---- 主按钮的四种形态 ----
    if (p.status === 'SOLD_OUT') {
      el.btnReserve.textContent = '已售罄';
      el.btnReserve.classList.add('btn-disabled');
      el.btnReserve.disabled = true;
      showNotice('orange', '该商品已售罄，卖家暂时不再出售。');
    } else if (p.status === 'OFFLINE') {
      el.btnReserve.textContent = '已下架';
      el.btnReserve.classList.add('btn-disabled');
      el.btnReserve.disabled = true;
      showNotice('gray', '该商品已下架，重新上架需卖家重新提交审核。');
    } else if (p.status === 'PENDING') {
      // REQ-035：待审核商品不渲染预约按钮
      el.btnReserve.style.display = 'none';
      showNotice('gray', '该商品正在审核中，审核通过后才能被预约。');
    } else if (p.reserved) {
      el.btnReserve.textContent = '已预约 · 等待卖家确认';
      el.btnReserve.classList.add('btn-disabled');
      el.btnReserve.disabled = true;
      showNotice('purple', '你已预约该商品，卖家确认后会通知你付款。');
    } else {
      el.btnReserve.textContent = '我要预约';
      el.btnReserve.classList.remove('btn-disabled');
      el.btnReserve.disabled = false;
      el.notice.style.display = 'none';
    }
  }

  function showNotice(kind, text) {
    el.notice.className = 'notice ' + kind;
    el.notice.textContent = text;
    el.notice.style.display = 'block';
  }

  /* ---------- 预约（REQ-014 / REQ-016） ---------- */
  el.btnReserve.addEventListener('click', () => {
    if (el.btnReserve.disabled) return;

    openModal(`
      <h3>确认预约</h3>
      <p>预约后卖家会收到意向通知；<b>同一商品每人只能预约一次</b>，确认后生成未支付订单。</p>
      <div class="modal-foot">
        <button class="btn btn-ghost" id="mCancel">取消</button>
        <button class="btn" id="mOk">确认预约</button>
      </div>`);

    $('mCancel').onclick = closeModal;
    $('mOk').onclick = async () => {
      closeModal();
      const res = await api.createReservation(id);
      if (res.code !== 0) {
        toast(res.message);
        if (res.code === 40901) {   // 重复预约：按钮直接变已预约
          el.btnReserve.textContent = '已预约 · 等待卖家确认';
          el.btnReserve.classList.add('btn-disabled');
          el.btnReserve.disabled = true;
          showNotice('purple', '你已预约该商品，卖家确认后会通知你付款。');
        }
        return;
      }
      // 成功：原地翻转（按钮 + 提示条）
      el.btnReserve.textContent = '已预约 · 等待卖家确认';
      el.btnReserve.classList.add('btn-disabled');
      el.btnReserve.disabled = true;
      showNotice('purple', '预约成功！卖家确认后会通知你付款。');
      toast('预约成功，等待卖家确认');
    };
  });

  /* ---------- 举报（REQ-039） ---------- */
  const REASONS = ['商品信息虚假', '涉嫌违禁品', '价格异常引流', '盗用他人图片', '其他理由'];
  el.btnReport.addEventListener('click', () => {
    openModal(`
      <h3>举报该商品</h3>
      <p>请选择举报理由，管理员会尽快处理。</p>
      <div class="sheet-list" id="reasons">
        ${REASONS.map((r, i) => `<div class="sheet-item" data-r="${r}"><span>${r}</span><span>›</span></div>`).join('')}
      </div>
      <div class="modal-foot" style="margin-top:18px">
        <button class="btn btn-ghost" id="mCancel">取消</button>
      </div>`);
    $('mCancel').onclick = closeModal;
    document.querySelectorAll('#reasons .sheet-item').forEach((n) => {
      n.onclick = async () => {
        const res = await api.report('PRODUCT', id, n.dataset.r);
        closeModal();
        toast(res.code === 0 ? '举报已提交，管理员会尽快处理' : res.message);
      };
    });
  });

  /* ---------- 收藏 / 联系卖家 / 返回 ---------- */
  el.btnFav.addEventListener('click', () => toast('已收藏（演示）'));
  $('contactBtn').addEventListener('click', () => toast('（演示）打开与卖家的会话'));
  el.back.addEventListener('click', () => history.length > 1 ? history.back() : (location.href = 'home.html'));

  /* ---------- 启动 ---------- */
  const res = await api.getProduct(id);
  if (res.code === 40402) {
    renderMissing();
    toast('没有该商品');
  } else {
    render(res.data);
  }
})();
