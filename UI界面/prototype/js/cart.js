/* ==========================================================
   cart.js —— 购物车与确认订单（真实接口）
   列表：GET /cart      删除：DELETE /cart/{id}      改数量：PUT /cart/{id}
   下单：POST /orders  { items:[{productId,quantity}], receiver:{name,phone,address} }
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
    confirmList: $('confirmList'), cGoods: $('cGoods'), cTotal: $('cTotal'),
    cCount: $('cCount'), cSum: $('cSum'),
    addrName: $('addrName'), addrText: $('addrText'), addrEdit: $('addrEdit'), addrForm: $('addrForm'),
    toast: $('toast'), mask: $('mask'), modal: $('modal'),
  };

  let items = [];               // 后端购物车数据
  const selected = new Set();   // 选中的 cartId
  let addrOpen = false;
  let receiver = { name: '', phone: '', address: '' };

  function toast(msg, ms) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), ms || 2000);
  }
  function openModal(html) { el.modal.innerHTML = html; el.mask.classList.add('show'); }
  function closeModal() { el.mask.classList.remove('show'); }
  el.mask.addEventListener('click', (e) => { if (e.target === el.mask) closeModal(); });

  const valid = (it) => it.status === 'PUBLISHED';
  const price = (it) => Number(it.price);

  /* ---------- 加载 ---------- */
  async function load() {
    const res = await api.listCart();
    if (res.code !== 0) {
      el.cartEmpty.style.display = 'block';
      el.cartList.innerHTML = '';
      toast(res.message || '加载失败');
      return;
    }
    items = (res.data || []).map((it) => ({
      cartId: it.cartId,
      productId: it.productId,
      title: it.title,
      price: it.price,
      quantity: it.quantity || 1,
      status: it.status,
      cover: it.cover,
    }));

    // 默认全选有效商品
    selected.clear();
    items.filter(valid).forEach((it) => selected.add(it.cartId));
    renderCart();
  }

  /* ---------- 渲染 ---------- */
  function renderCart() {
    el.cartEmpty.style.display = items.length ? 'none' : 'block';

    el.cartList.innerHTML = items.map((it) => {
      const ok = valid(it);
      return `
      <div class="row-card">
        <div class="cart-row">
          <div class="check${selected.has(it.cartId) && ok ? ' on' : ''}" data-check="${it.cartId}"
               style="${ok ? '' : 'opacity:.35;pointer-events:none'}">✓</div>
          <div class="row-thumb" style="width:72px;height:72px;font-size:24px">
            ${it.cover ? `<img src="${it.cover}" alt="">` : '📦'}
          </div>
          <div class="cart-info">
            <div class="row-title">${it.title}</div>
            <div class="row-sub">
              ${ok ? '<span>在售</span>' : `<span class="invalid-tag">商品已下架或售罄</span>`}
            </div>
            <div style="display:flex;align-items:flex-end;gap:10px">
              <div class="row-price">¥${it.price}</div>
              ${ok ? `<div class="stepper" data-step="${it.cartId}">
                <button type="button" data-act="minus">−</button><span>${it.quantity}</span><button type="button" data-act="plus">+</button>
              </div>` : ''}
              <button class="btn-s" style="margin-left:auto;height:28px;padding:0 10px" data-del="${it.cartId}">删除</button>
            </div>
          </div>
        </div>
      </div>`;
    }).join('');

    updateSummary();
  }

  const selectedItems = () => items.filter((it) => valid(it) && selected.has(it.cartId));

  function updateSummary() {
    const picked = selectedItems();
    const sum = picked.reduce((s, i) => s + price(i) * i.quantity, 0);
    const count = picked.reduce((s, i) => s + i.quantity, 0);
    el.selCount.textContent = count;
    el.sum.textContent = sum.toFixed(2).replace(/\.00$/, '');
    const allValid = items.filter(valid);
    el.checkAll.classList.toggle('on', allValid.length > 0 && allValid.every((i) => selected.has(i.cartId)));
  }

  /* ---------- 交互 ---------- */
  el.cartList.addEventListener('click', async (e) => {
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
      const res = await api.removeCart(id);
      if (res.code !== 0) { toast(res.message); return; }
      toast('已从购物车移除');
      await load();
      return;
    }

    const step = e.target.closest('[data-act]');
    if (step) {
      const id = Number(step.closest('[data-step]').dataset.step);
      const it = items.find((i) => i.cartId === id);
      if (!it) return;
      const next = step.dataset.act === 'plus' ? it.quantity + 1 : Math.max(1, it.quantity - 1);
      if (next === it.quantity) return;
      const res = await api.updateCart(id, next);
      if (res.code !== 0) { toast(res.message); return; }
      it.quantity = next;
      renderCart();
    }
  });

  el.checkAll.addEventListener('click', () => {
    const allValid = items.filter(valid);
    const isAll = allValid.length > 0 && allValid.every((i) => selected.has(i.cartId));
    if (isAll) selected.clear();
    else allValid.forEach((i) => selected.add(i.cartId));
    renderCart();
  });

  /* ---------- 去结算 ---------- */
  $('btnCheckout').addEventListener('click', () => {
    const picked = selectedItems();
    if (!picked.length) { toast('请先选择要购买的商品'); return; }
    if (new Set(picked.map((i) => i.productId)).size !== picked.length) {
      toast('同一商品只能保留一件');
      return;
    }

    el.cartView.style.display = 'none';
    el.cartFoot.style.display = 'none';
    el.confirmView.style.display = 'block';
    el.confirmFoot.style.display = 'flex';
    el.headTitle.textContent = '确认订单';
    document.querySelector('.scroll').scrollTop = 0;

    const goods = picked.reduce((s, i) => s + price(i) * i.quantity, 0);
    const count = picked.reduce((s, i) => s + i.quantity, 0);

    el.confirmList.innerHTML = picked.map((it) => `
      <div class="row-card">
        <div class="cart-row">
          <div class="row-thumb" style="width:64px;height:64px;font-size:22px">
            ${it.cover ? `<img src="${it.cover}" alt="">` : '📦'}
          </div>
          <div class="cart-info">
            <div class="row-title">${it.title}</div>
            <div class="row-sub"><span>×${it.quantity}</span></div>
          </div>
          <div class="row-price">¥${price(it) * it.quantity}</div>
        </div>
      </div>`).join('');

    el.cGoods.textContent = '¥' + goods.toFixed(2).replace(/\.00$/, '');
    el.cTotal.textContent = '¥' + goods.toFixed(2).replace(/\.00$/, '');
    el.cCount.textContent = count;
    el.cSum.textContent = goods.toFixed(2).replace(/\.00$/, '');
  });

  /* ---------- 收货信息 ---------- */
  async function prefillReceiver() {
    const res = await api.me();
    if (res.code === 0) {
      receiver.name = res.data.nickname || '';
      receiver.phone = res.data.phone || '';
      el.addrName.textContent = receiver.name + (receiver.phone ? ' · ' + mask(receiver.phone) : '');
      el.addrText.textContent = receiver.address || '未填写地址，点击"修改"补充';
    }
  }
  const mask = (p) => (p && p.length === 11 ? p.slice(0, 3) + '****' + p.slice(-4) : p || '');

  el.addrEdit.addEventListener('click', () => {
    addrOpen = !addrOpen;
    el.addrForm.style.display = addrOpen ? 'block' : 'none';
    el.addrEdit.textContent = addrOpen ? '收起' : '修改';
    if (addrOpen) $('fName').value = receiver.name;
    if (addrOpen && !$('fPhone').value) $('fPhone').value = receiver.phone;
  });

  ['fName', 'fPhone', 'fAddr'].forEach((id) => {
    $(id).addEventListener('input', () => {
      receiver.name = $('fName').value.trim();
      receiver.phone = $('fPhone').value.trim();
      receiver.address = $('fAddr').value.trim();
      el.addrName.textContent = (receiver.name || '未填写') + (receiver.phone ? ' · ' + mask(receiver.phone) : '');
      el.addrText.textContent = receiver.address || '未填写地址';
    });
  });

  /* ---------- 提交订单 ---------- */
  $('btnSubmitOrder').addEventListener('click', () => {
    const picked = selectedItems();
    if (!picked.length) { toast('请先选择要购买的商品'); return; }
    if (!receiver.name || !receiver.phone || !receiver.address) {
      toast('请先补充收货人、电话、地址');
      addrOpen = true;
      el.addrForm.style.display = 'block';
      el.addrEdit.textContent = '收起';
      return;
    }

    const goods = picked.reduce((s, i) => s + price(i) * i.quantity, 0);
    openModal(`
      <h3>提交订单</h3>
      <p>共 ${picked.length} 件，应付 <b>¥${goods.toFixed(2).replace(/\.00$/, '')}</b>。下单后订单信息不可修改，请确认收货信息无误。</p>
      <div class="modal-foot">
        <button class="btn btn-ghost" id="mC">再看看</button>
        <button class="btn" id="mOk">提交</button>
      </div>`);
    $('mC').onclick = closeModal;
    $('mOk').onclick = async () => {
      closeModal();
      const res = await api.createOrder({
        items: picked.map((i) => ({ productId: i.productId, quantity: i.quantity })),
        receiver: { name: receiver.name, phone: receiver.phone, address: receiver.address },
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

  /* ---------- 启动 ---------- */
  prefillReceiver();
  load();

  if ((location.hash || '').indexOf('confirm') >= 0) {
    setTimeout(() => $('btnCheckout').click(), 600);
  }
})();
