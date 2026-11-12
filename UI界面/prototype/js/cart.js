/* ==========================================================
   cart.js —— 界面6 购物车与确认订单
   覆盖需求：REQ-020 多件一次结算、REQ-019 收货信息预填可改、下单后不可改（REQ-023）
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = {
    headTitle: $('headTitle'), back: $('back'),
    cartList: $('cartList'), cartEmpty: $('cartEmpty'), goHome: $('goHome'),
    cartView: $('cartView'), confirmView: $('confirmView'),
    cartFoot: $('cartFoot'), confirmFoot: $('confirmFoot'),
    checkAll: $('checkAll'), selCount: $('selCount'), sum: $('sum'),
    confirmList: $('confirmList'), cGoods: $('cGoods'), cTotal: $('cTotal'), cCount: $('cCount'), cSum: $('cSum'),
    addrName: $('addrName'), addrText: $('addrText'), addrEdit: $('addrEdit'), addrForm: $('addrForm'),
    toast: $('toast'), mask: $('mask'), modal: $('modal'),
  };

  const selected = new Set();   // 选中的 cartItem.id
  let addrOpen = false;

  function toast(msg, ms) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), ms || 2000);
  }
  function openModal(html) { el.modal.innerHTML = html; el.mask.classList.add('show'); }
  function closeModal() { el.mask.classList.remove('show'); }
  el.mask.addEventListener('click', (e) => { if (e.target === el.mask) closeModal(); });

  /* ---------- 渲染购物车 ---------- */
  function renderCart() {
    const list = mock.cart;
    el.cartEmpty.style.display = list.length ? 'none' : 'block';

    el.cartList.innerHTML = list.map((it) => `
      <div class="row-card">
        <div class="cart-row">
          <div class="check${selected.has(it.id) ? ' on' : ''}" data-check="${it.id}">✓</div>
          <div class="row-thumb" style="width:72px;height:72px;font-size:28px">${it.emoji}</div>
          <div class="cart-info">
            <div class="row-title">${it.title}</div>
            <div class="row-sub">
              ${it.invalid ? `<span class="invalid-tag">${it.invalidReason}</span>` : `<span>${it.seller}</span>`}
            </div>
            <div style="display:flex;align-items:flex-end;gap:10px">
              <div class="row-price">¥${it.price}</div>
              ${it.invalid ? '' : `<div class="stepper" data-step="${it.id}">
                <button type="button" data-act="minus">−</button><span>${it.qty}</span><button type="button" data-act="plus">+</button>
              </div>`}
              <button class="btn-s" style="margin-left:auto;height:28px;padding:0 10px" data-del="${it.id}">删除</button>
            </div>
          </div>
        </div>
      </div>`).join('');

    updateSummary();
  }

  function selectedItems() {
    return mock.cart.filter((it) => !it.invalid && selected.has(it.id));
  }

  function updateSummary() {
    const items = selectedItems();
    const sum = items.reduce((s, i) => s + i.price * i.qty, 0);
    const count = items.reduce((s, i) => s + i.qty, 0);
    el.selCount.textContent = count;
    el.sum.textContent = sum;
    const all = mock.cart.filter((i) => !i.invalid);
    el.checkAll.classList.toggle('on', all.length > 0 && all.every((i) => selected.has(i.id)));
  }

  /* ---------- 交互 ---------- */
  el.cartList.addEventListener('click', (e) => {
    const chk = e.target.closest('[data-check]');
    if (chk) {
      const id = Number(chk.dataset.check);
      selected.has(id) ? selected.delete(id) : selected.add(id);
      renderCart();
      return;
    }
    const del = e.target.closest('[data-del]');
    if (del) {
      const id = Number(del.dataset.del);
      mock.cart = mock.cart.filter((i) => i.id !== id);
      selected.delete(id);
      toast('已从购物车移除');
      renderCart();
      return;
    }
    const step = e.target.closest('[data-act]');
    if (step) {
      const id = Number(step.closest('[data-step]').dataset.step);
      const it = mock.cart.find((i) => i.id === id);
      if (step.dataset.act === 'plus') it.qty += 1;
      else it.qty = Math.max(1, it.qty - 1);
      renderCart();
    }
  });

  el.checkAll.addEventListener('click', () => {
    const all = mock.cart.filter((i) => !i.invalid);
    const isAll = all.every((i) => selected.has(i.id));
    if (isAll) selected.clear();
    else all.forEach((i) => selected.add(i.id));
    renderCart();
  });

  /* ---------- 去结算 → 确认订单 ---------- */
  $('btnCheckout').addEventListener('click', () => {
    const items = selectedItems();
    if (!items.length) { toast('请先选择要购买的商品'); return; }

    el.cartView.style.display = 'none';
    el.cartFoot.style.display = 'none';
    el.confirmView.style.display = 'block';
    el.confirmFoot.style.display = 'flex';
    el.headTitle.textContent = '确认订单';
    window.scrollTo(0, 0);
    document.querySelector('.scroll').scrollTop = 0;

    const goods = items.reduce((s, i) => s + i.price * i.qty, 0);
    const count = items.reduce((s, i) => s + i.qty, 0);

    el.confirmList.innerHTML = items.map((it) => `
      <div class="row-card">
        <div class="cart-row">
          <div class="row-thumb" style="width:64px;height:64px;font-size:26px">${it.emoji}</div>
          <div class="cart-info">
            <div class="row-title">${it.title}</div>
            <div class="row-sub"><span>×${it.qty}</span></div>
          </div>
          <div class="row-price">¥${it.price * it.qty}</div>
        </div>
      </div>`).join('');

    el.cGoods.textContent = '¥' + goods;
    el.cTotal.textContent = '¥' + goods;
    el.cCount.textContent = count;
    el.cSum.textContent = goods;
  });

  /* ---------- 收货信息预填 + 可改（REQ-019） ---------- */
  el.addrEdit.addEventListener('click', () => {
    addrOpen = !addrOpen;
    el.addrForm.style.display = addrOpen ? 'block' : 'none';
    el.addrEdit.textContent = addrOpen ? '收起' : '修改';
    if (addrOpen) {
      $('fName').value = el.addrName.textContent.split(' · ')[0];
    }
  });

  ['fName', 'fPhone', 'fAddr'].forEach((id) => {
    $(id).addEventListener('input', () => {
      const name = $('fName').value.trim() || '未填写';
      const phone = $('fPhone').value.trim();
      const masked = phone.length >= 11 ? phone.slice(0, 3) + '****' + phone.slice(-4) : phone;
      el.addrName.textContent = name + (masked ? ' · ' + masked : '');
      el.addrText.textContent = $('fAddr').value.trim() || '未填写地址';
    });
  });

  /* ---------- 提交订单（REQ-019 / REQ-023 下单后不可改） ---------- */
  $('btnSubmitOrder').addEventListener('click', () => {
    const items = selectedItems();
    const goods = items.reduce((s, i) => s + i.price * i.qty, 0);
    openModal(`
      <h3>提交订单</h3>
      <p>共 ${el.cCount.textContent} 件，应付 <b>¥${goods}</b>。下单后<b>订单信息不可修改</b>，请确认收货信息无误。</p>
      <div class="modal-foot">
        <button class="btn btn-ghost" id="mC">再看看</button>
        <button class="btn" id="mOk">提交</button>
      </div>`);
    $('mC').onclick = closeModal;
    $('mOk').onclick = () => {
      closeModal();
      const orderNo = 'O20261026' + String(Math.floor(Math.random() * 9000) + 1000);
      mock.cart = mock.cart.filter((i) => !selected.has(i.id));
      openModal(`
        <h3>下单成功</h3>
        <p>订单号 <b>${orderNo}</b>，状态「待付款」。请尽快完成支付。</p>
        <div class="modal-foot">
          <button class="btn btn-ghost" id="mBack">返回首页</button>
          <button class="btn" id="mPay">去支付</button>
        </div>`);
      $('mBack').onclick = () => (location.href = 'home.html');
      $('mPay').onclick = () => (location.href = 'order.html');
    };
  });

  el.back.addEventListener('click', () => {
    if (el.confirmView.style.display === 'block') {
      el.confirmView.style.display = 'none';
      el.confirmFoot.style.display = 'none';
      el.cartView.style.display = 'block';
      el.cartFoot.style.display = 'flex';
      el.headTitle.textContent = '购物车';
      renderCart();
    } else {
      location.href = 'home.html';
    }
  });

  el.goHome.addEventListener('click', () => (location.href = 'home.html'));

  /* ---------- 默认全选有效商品 ---------- */
  mock.cart.filter((i) => !i.invalid).forEach((i) => selected.add(i.id));
  renderCart();

  /* ---------- 截图辅助：#confirm 直接进确认订单 ---------- */
  if ((location.hash || '').indexOf('confirm') >= 0) {
    $('btnCheckout').click();
  }
})();
