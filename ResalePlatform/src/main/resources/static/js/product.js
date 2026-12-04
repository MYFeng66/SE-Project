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
    slidePrev: $('slidePrev'), slideNext: $('slideNext'),
    slideCount: $('slideCount'), dots: $('dots'),
    reviewList: $('reviewList'), reviewSummary: $('reviewSummary'),
    price: $('price'), priceOrigin: $('priceOrigin'), title: $('title'),
    category: $('category'), views: $('views'), statusBadge: $('statusBadge'),
    notice: $('notice'), sellerAvatar: $('sellerAvatar'), sellerName: $('sellerName'), sellerSub: $('sellerSub'),
    btnReserve: $('btnReserve'), btnBuy: $('btnBuy'), btnReport: $('btnReport'), btnFav: $('btnFav'),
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

  /* ---------- 图片轮播：左右按钮 + 圆点 + 触摸滑动 ---------- */
  let slides = [];
  let slideIdx = 0;

  function setupGallery(images, categoryText) {
    slides = images.length ? images : [];
    slideIdx = 0;

    if (!slides.length) {
      el.slideMain.innerHTML = `<span class="thumb-ph">${categoryText || '闲置'}</span>`;
      el.slidePrev.style.display = 'none';
      el.slideNext.style.display = 'none';
      el.slideCount.textContent = '';
      el.dots.innerHTML = '';
      return;
    }

    el.dots.innerHTML = slides.map((_, i) => `<i data-i="${i}"${i === 0 ? ' class="on"' : ''}></i>`).join('');
    const multi = slides.length > 1;
    el.slidePrev.style.display = multi ? '' : 'none';
    el.slideNext.style.display = multi ? '' : 'none';
    el.dots.style.display = multi ? '' : 'none';
    paintSlide();

    el.dots.querySelectorAll('i').forEach((dot) => {
      dot.addEventListener('click', () => goSlide(Number(dot.dataset.i)));
    });
  }

  function paintSlide() {
    const src = slides[slideIdx];
    el.slideMain.innerHTML = `<img src="${src}" alt="" class="slide-img">`;
    el.slideCount.textContent = slides.length > 1 ? (slideIdx + 1) + ' / ' + slides.length : '';
    if (el.dots) {
      el.dots.querySelectorAll('i').forEach((d, i) => d.classList.toggle('on', i === slideIdx));
    }
  }

  function goSlide(i) {
    if (!slides.length) return;
    slideIdx = (i + slides.length) % slides.length;
    paintSlide();
  }

  el.slidePrev.addEventListener('click', () => goSlide(slideIdx - 1));
  el.slideNext.addEventListener('click', () => goSlide(slideIdx + 1));

  // 触摸滑动
  (function () {
    let startX = 0, startY = 0, tracking = false;
    el.gallery.addEventListener('touchstart', (e) => {
      if (e.touches.length !== 1) return;
      startX = e.touches[0].clientX;
      startY = e.touches[0].clientY;
      tracking = true;
    }, { passive: true });
    el.gallery.addEventListener('touchend', (e) => {
      if (!tracking) return;
      tracking = false;
      const t = e.changedTouches[0];
      const dx = t.clientX - startX;
      const dy = t.clientY - startY;
      if (Math.abs(dx) > 40 && Math.abs(dx) > Math.abs(dy)) {
        goSlide(slideIdx + (dx < 0 ? 1 : -1));
      }
    }, { passive: true });
  })();

  // 键盘左右键
  document.addEventListener('keydown', (e) => {
    if (!slides.length) return;
    if (e.key === 'ArrowLeft') goSlide(slideIdx - 1);
    if (e.key === 'ArrowRight') goSlide(slideIdx + 1);
  });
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
    el.btnBuy.classList.add('btn-disabled');
    el.btnBuy.textContent = '不可购买';
    el.btnReport.style.display = 'none';
    $('goHome').onclick = () => (location.href = 'home.html');
    el.headTitle.textContent = '商品详情';
  }

  /* ---------- 渲染：正常 ---------- */
  function render(p) {
    el.headTitle.textContent = '商品详情';
    setupGallery(p.images || [], p.categoryText);
    el.price.textContent = p.price;
    el.priceOrigin.textContent = '¥' + Math.round(p.price * 1.6);
    el.title.textContent = p.title;
    el.category.textContent = p.categoryText;
    el.views.textContent = p.views + ' 浏览';
    el.sellerName.textContent = p.seller;
    el.sellerAvatar.textContent = p.seller.slice(0, 1);
    el.sellerSub.textContent = '本商品卖家';

    const b = BADGE[p.status] || BADGE.PUBLISHED;
    el.statusBadge.textContent = b.text;
    el.statusBadge.className = 'badge ' + b.cls;

    // ---- 主按钮形态：预约 + 立即购买 ----
    const disableBuy = (txt) => {
      el.btnBuy.textContent = txt;
      el.btnBuy.classList.add('btn-disabled');
      el.btnBuy.disabled = true;
    };
    const enableBuy = () => {
      el.btnBuy.textContent = '立即购买';
      el.btnBuy.classList.remove('btn-disabled');
      el.btnBuy.disabled = false;
    };

    if (p.status === 'SOLD_OUT') {
      el.btnReserve.textContent = '已售罄';
      el.btnReserve.classList.add('btn-disabled');
      el.btnReserve.disabled = true;
      disableBuy('已售罄');
      showNotice('orange', '该商品已售罄，卖家暂时不再出售。');
    } else if (p.status === 'OFFLINE') {
      el.btnReserve.textContent = '已下架';
      el.btnReserve.classList.add('btn-disabled');
      el.btnReserve.disabled = true;
      disableBuy('已下架');
      showNotice('gray', '该商品已下架，重新上架需卖家重新提交审核。');
    } else if (p.status === 'PENDING') {
      // REQ-035：待审核商品不渲染预约 / 购买按钮
      el.btnReserve.style.display = 'none';
      el.btnBuy.style.display = 'none';
      showNotice('gray', '该商品正在审核中，审核通过后才能被预约或购买。');
    } else {
      // PUBLISHED：购买始终可用；预约在已预约时置灰
      enableBuy();
      if (p.reserved) {
        el.btnReserve.textContent = '已预约 · 等待卖家确认';
        el.btnReserve.classList.add('btn-disabled');
        el.btnReserve.disabled = true;
        showNotice('purple', '你已预约该商品，卖家确认后会通知你付款；也可以直接下单购买。');
      } else {
        el.btnReserve.textContent = '我要预约';
        el.btnReserve.classList.remove('btn-disabled');
        el.btnReserve.disabled = false;
        el.notice.style.display = 'none';
      }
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

  /* ---------- 立即购买（POST /orders） ---------- */
  el.btnBuy.addEventListener('click', async () => {
    if (el.btnBuy.disabled) return;

    // 预填当前登录人信息
    const meRes = await api.me();
    const pre = meRes.code === 0 && meRes.data ? meRes.data : {};

    openModal(`
      <h3>立即购买</h3>
      <p>确认收货信息后提交订单，下单后信息不可修改。</p>
      <div class="addr-field"><label>收货人</label><input id="bName" value="${pre.nickname || ''}"></div>
      <div class="addr-field"><label>手机号</label><input id="bPhone" value="${pre.phone || ''}"></div>
      <div class="addr-field"><label>收货地址</label><textarea id="bAddr" rows="2" placeholder="如：某大学东区 3 栋 201"></textarea></div>
      <div class="field-error" id="bErr">请填写收货人、手机号与地址</div>
      <div class="modal-foot" style="margin-top:16px">
        <button class="btn btn-ghost" id="mCancel">取消</button>
        <button class="btn" id="mOk">提交订单</button>
      </div>`);
    $('mCancel').onclick = closeModal;
    $('mOk').onclick = async () => {
      const name = $('bName').value.trim();
      const phone = $('bPhone').value.trim();
      const address = $('bAddr').value.trim();
      if (!name || !phone || !address) { $('bErr').classList.add('show'); return; }

      closeModal();
      const res = await api.createOrder({
        items: [{ productId: Number(id), quantity: 1 }],
        receiver: { name, phone, address },
      });
      if (res.code !== 0) { toast(res.message); return; }

      openModal(`
        <h3>下单成功</h3>
        <p>订单号 <b>${res.data.orderNo}</b>，状态「待付款」。请尽快完成支付。</p>
        <div class="modal-foot">
          <button class="btn btn-ghost" id="mBack">返回首页</button>
          <button class="btn" id="mPay">去支付</button>
        </div>`);
      $('mBack').onclick = () => (location.href = 'home.html');
      $('mPay').onclick = () => (location.href = 'order.html?no=' + res.data.orderNo);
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
  /* ---------- 收藏（本地持久化；后端暂无收藏表） ---------- */
  function paintFav() {
    const on = api.fav.has(id);
    el.btnFav.classList.toggle('active', on);
    el.btnFav.style.color = on ? 'var(--c-primary)' : '';
    const svg = el.btnFav.querySelector('svg');
    if (svg) svg.setAttribute('fill', on ? 'currentColor' : 'none');
    el.btnFav.lastChild.textContent = on ? ' 已收藏' : ' 收藏';
  }
  el.btnFav.addEventListener('click', async () => {
    el.btnFav.disabled = true;
    const r = await api.fav.toggle(id);
    el.btnFav.disabled = false;
    if (r.code !== 0) {
      toast(r.message || '操作失败');
      return;
    }
    toast(r.on ? '已加入收藏' : '已取消收藏');
    paintFav();
  });

  /* ---------- 买家评价（GET /reviews） ---------- */
  function stars(n) {
    const v = Math.max(0, Math.min(5, Number(n) || 0));
    return '★★★★★'.slice(0, v) + '☆☆☆☆☆'.slice(0, 5 - v);
  }

  async function loadReviews() {
    const res = await api.productReviews(1, 5);
    if (!el.reviewList) return;
    if (res.code !== 0) {
      el.reviewList.innerHTML = `<div style="font-size:13px;color:var(--c-text-3)">${res.message || '评价加载失败'}</div>`;
      return;
    }
    const list = (res.data || []);
    const total = res.total || list.length;
    if (el.reviewSummary) {
      el.reviewSummary.textContent = total ? `${total} 条评价` : '';
    }
    if (!list.length) {
      el.reviewList.innerHTML = `<div style="font-size:13px;color:var(--c-text-3)">还没有评价，完成交易后可评价卖家</div>`;
      return;
    }
    el.reviewList.innerHTML = list.map((r) => `
      <div style="border-top:1px solid var(--c-line);padding-top:10px">
        <div style="display:flex;align-items:center;gap:8px;font-size:13px">
          <span style="color:#f5a623;letter-spacing:1px">${stars(r.rating)}</span>
          <span style="color:var(--c-text-3);font-size:12px">${(r.createTime || '').replace('T', ' ').slice(0, 10)}</span>
        </div>
        <div style="font-size:13.5px;color:var(--c-text-2);line-height:1.7;margin-top:6px">${r.content || ''}</div>
        ${r.appendContent ? `<div style="font-size:12.5px;color:var(--c-text-3);margin-top:4px">追评：${r.appendContent}</div>` : ''}
        ${Array.isArray(r.images) && r.images.length
          ? `<div style="display:flex;gap:8px;margin-top:8px">${r.images.map((u) => `<img src="${u}" style="width:68px;height:68px;object-fit:cover;border-radius:8px" alt="">`).join('')}</div>`
          : ''}
        ${Array.isArray(r.replies) && r.replies.length
          ? `<div style="margin-top:6px;background:var(--c-bg);border-radius:8px;padding:8px 10px;font-size:12.5px;color:var(--c-text-2)">卖家回复：${r.replies[0].content}</div>`
          : ''}
      </div>`).join('');
  }
  /* ---------- 联系卖家（会话 UI，绑定当前真实卖家；消息本地存储） ---------- */
  let currentProduct = null;

  const chatKey = () => 'resale.chat.' + (currentProduct ? currentProduct.id : '0');
  function loadChat() { try { return JSON.parse(localStorage.getItem(chatKey()) || '[]'); } catch (e) { return []; } }
  function saveChat(list) { localStorage.setItem(chatKey(), JSON.stringify(list)); }

  function openContact() {
    if (!currentProduct) { toast('商品信息加载中，请稍候'); return; }
    const seller = currentProduct.seller || '卖家';
    const thread = loadChat();
    const bubbles = thread.length
      ? thread.map((m) => `
          <div style="display:flex;${m.from === 'me' ? 'justify-content:flex-end' : ''}">
            <div style="max-width:78%;padding:8px 12px;border-radius:12px;font-size:13.5px;line-height:1.55;
              background:${m.from === 'me' ? 'var(--c-primary)' : 'var(--c-bg)'};
              color:${m.from === 'me' ? '#fff' : 'var(--c-text)'}">
              ${m.text}
              <div style="font-size:10px;opacity:.7;margin-top:3px;text-align:${m.from === 'me' ? 'right' : 'left'}">${m.time}</div>
            </div>
          </div>`).join('')
      : `<div style="font-size:13px;color:var(--c-text-3);text-align:center;padding:12px 0">向「${seller}」咨询商品情况</div>`;

    openModal(`
      <h3>联系卖家</h3>
      <div style="display:flex;align-items:center;gap:10px;padding:6px 0">
        <div class="avatar" style="width:40px;height:40px;font-size:16px">${seller.slice(0, 1)}</div>
        <div>
          <div style="font-size:14px;font-weight:500">${seller}</div>
          <div style="font-size:11px;color:var(--c-text-3)">关于：${currentProduct.title}</div>
        </div>
      </div>
      <div style="display:flex;flex-direction:column;gap:8px;max-height:36vh;overflow-y:auto;padding:10px 0;border-top:1px solid var(--c-line)">
        ${bubbles}
      </div>
      <div class="addr-field"><textarea id="chatInput" rows="2" placeholder="想问问卖家什么？"></textarea></div>
      <div class="modal-foot" style="margin-top:12px">
        <button class="btn btn-ghost" id="mCancel">关闭</button>
        <button class="btn" id="mSend">发送</button>
      </div>`);
    $('mCancel').onclick = closeModal;
    $('mSend').onclick = sendChat;
  }

  function sendChat() {
    const text = ($('chatInput').value || '').trim();
    if (!text) { toast('请输入内容'); return; }
    const now = new Date();
    const pad = (n) => String(n).padStart(2, '0');
    const time = now.getFullYear() + '-' + pad(now.getMonth() + 1) + '-' + pad(now.getDate())
      + ' ' + pad(now.getHours()) + ':' + pad(now.getMinutes());
    const list = loadChat();
    list.push({ from: 'me', text, time });
    saveChat(list);
    openContact();
    toast('已发送（本地演示）');
  }

  $('contactBtn').addEventListener('click', openContact);

  /* ---------- 点击卖家这一行进入卖家主页 ---------- */
  document.querySelector('.seller').addEventListener('click', (e) => {
    if (e.target.closest('#contactBtn')) return;
    if (!currentProduct) return;
    const q = [];
    if (currentProduct.sellerId != null) q.push('sellerId=' + encodeURIComponent(currentProduct.sellerId));
    if (currentProduct.seller) q.push('seller=' + encodeURIComponent(currentProduct.seller));
    if (!q.length) return;
    location.href = 'seller.html?' + q.join('&');
  });
  el.back.addEventListener('click', () => history.length > 1 ? history.back() : (location.href = 'home.html'));

  /* ---------- 启动 ---------- */
  const res = await api.getProduct(id);
  if (res.code !== 0 || !res.data) {
    renderMissing();
    toast(res.message || '没有该商品');
    return;
  }
  const p = res.data;
  currentProduct = p;
  if (p.canBeReserved === false && p.status === 'PUBLISHED') p.reserved = true;
  render(p);
  await api.fav.load();
  paintFav();
  loadReviews();
})();
