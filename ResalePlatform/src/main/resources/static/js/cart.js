/* ==========================================================
   cart.js —— 购物车与确认订单（真实接口）
   列表：GET /cart      删除：DELETE /cart/{id}      改数量：PUT /cart/{id}
   下单：POST /orders  { items:[{productId,quantity}], addressId }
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
    addrName: $('addrName'), addrText: $('addrText'), addrEdit: $('addrEdit'),
    toast: $('toast'), mask: $('mask'), modal: $('modal'),
  };

  let items = [];               // 后端购物车数据
  const selected = new Set();   // 选中的 cartId
  let addresses = [];           // 收货地址簿
  let address = null;           // 当前选中的收货地址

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

  /* ---------- 收货地址 ---------- */
  const esc = (s) => String(s == null ? '' : s).replace(/[&<>"']/g, (c) => (
    { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]
  ));
  const maskPhone = (p) => (p && p.length === 11 ? p.slice(0, 3) + '****' + p.slice(-4) : esc(p));

  function pickOnMap(target) {
    if (!window.AmapPicker || !AmapPicker.configured()) {
      toast('请先配置高德 Key（js/map-key.js）与安全密钥（js/map-secret.js）');
      return;
    }
    AmapPicker.open({
      onPick: (p) => {
        target.value = p.address;
        toast('已回填地图地址，可继续补充门牌号');
      },
    });
  }

  function pickRegion(target) {
    if (!window.RegionPicker || !window.AmapPicker || !AmapPicker.configured()) {
      toast('请先配置高德 Key（js/map-key.js）与安全密钥（js/map-secret.js）');
      return;
    }
    RegionPicker.open({ onPick: (text) => { target.value = text; } });
  }

  function composeAddress(region, detail) {
    region = (region || '').trim();
    detail = (detail || '').trim();
    if (!region) return detail;
    if (!detail) return region;
    return detail.startsWith(region) ? detail : region + detail;
  }

  async function loadAddresses() {
    const res = await api.addresses();
    if (res.code !== 0) {
      addresses = [];
      address = null;
      paintAddress();
      return;
    }
    addresses = (res.data || []).map((a) => ({
      addressId: a.addressId,
      name: a.receiverName,
      phone: a.receiverPhone,
      address: a.receiverAddress,
      isDefault: !!a.isDefault,
    }));
    address = addresses.find((a) => a.isDefault) || addresses[0] || null;
    paintAddress();
  }

  function paintAddress() {
    if (address) {
      el.addrName.textContent = address.name + (address.phone ? ' · ' + maskPhone(address.phone) : '');
      el.addrText.textContent = address.address;
      el.addrEdit.textContent = '切换';
    } else {
      el.addrName.textContent = '请选择收货地址';
      el.addrText.textContent = '下单前请先添加收货地址';
      el.addrEdit.textContent = '添加';
    }
  }

  function openAddressPicker() {
    openModal(`
      <h3>选择收货地址</h3>
      <div id="pickList">
        ${addresses.length ? addresses.map((a) => `
          <div class="addr-opt${address && a.addressId === address.addressId ? ' on' : ''}" data-pick="${a.addressId}">
            <div class="addr-main">
              <div class="addr-name">${esc(a.name)}
                <span style="font-size:13px;color:var(--c-text-2);font-weight:400">${maskPhone(a.phone)}</span>
                ${a.isDefault ? '<span class="badge purple" style="margin-left:6px">默认</span>' : ''}
              </div>
              <div class="addr-text">${esc(a.address)}</div>
            </div>
            <div class="dot"></div>
          </div>`).join('')
        : '<p style="font-size:13px;color:var(--c-text-3)">还没有收货地址，请先新增。</p>'}
      </div>
      <div class="modal-foot" style="margin-top:16px">
        <button class="btn btn-ghost" id="mAddAddr">新增地址</button>
        <button class="btn btn-ghost" id="mCancel">取消</button>
      </div>`);
    $('mCancel').onclick = closeModal;
    $('mAddAddr').onclick = openAddressForm;
    document.querySelectorAll('#pickList [data-pick]').forEach((n) => {
      n.onclick = () => {
        address = addresses.find((a) => a.addressId === Number(n.dataset.pick)) || null;
        paintAddress();
        closeModal();
      };
    });
  }

  function openAddressForm() {
    openModal(`
      <h3>新增收货地址</h3>
      <div class="addr-field"><label>收货人</label><input id="aName" placeholder="如：李同学"></div>
      <div class="addr-field"><label>手机号</label><input id="aPhone" maxlength="11" placeholder="11 位手机号"></div>
      <div class="addr-field">
        <label>所在地区</label>
        <div class="region-input">
          <input id="aRegion" readonly placeholder="省 / 市 / 区县 / 街道">
          <button class="map-link" id="aRegionBtn" type="button">选择地区</button>
        </div>
      </div>
      <div class="addr-field">
        <label>详细地址</label>
        <textarea id="aAddr" rows="2" placeholder="楼栋、门牌号等，如：东区 3 栋 201"></textarea>
        <button class="map-link" id="aMap" type="button">地图选点</button>
      </div>
      <label class="addr-check"><input type="checkbox" id="aDef" ${addresses.length ? '' : 'checked'}> 设为默认地址</label>
      <div class="modal-foot" style="margin-top:16px">
        <button class="btn btn-ghost" id="mCancel">取消</button>
        <button class="btn" id="mOk">保存</button>
      </div>`);
    $('mCancel').onclick = addresses.length ? openAddressPicker : closeModal;
    $('mOk').onclick = async () => {
      const name = $('aName').value.trim();
      const phone = $('aPhone').value.trim();
      const addr = composeAddress($('aRegion').value, $('aAddr').value);
      if (!name || !phone || !addr) { toast('请填写收货人、手机号与地址'); return; }
      if (!/^1\d{10}$/.test(phone)) { toast('请输入 11 位手机号'); return; }

      const res = await api.createAddress({
        receiverName: name,
        receiverPhone: phone,
        receiverAddress: addr,
        isDefault: $('aDef').checked,
      });
      if (res.code !== 0) { toast(res.message); return; }
      await loadAddresses();
      const createdId = res.data && res.data.addressId;
      const created = createdId != null ? addresses.find((a) => a.addressId === Number(createdId)) : null;
      if (created) {
        address = created;
        paintAddress();
      }
      closeModal();
      toast('地址已添加');
    };
    $('aRegionBtn').onclick = () => pickRegion($('aRegion'));
    $('aMap').onclick = () => pickOnMap($('aRegion'));
  }

  el.addrEdit.addEventListener('click', openAddressPicker);

  /* ---------- 提交订单 ---------- */
  $('btnSubmitOrder').addEventListener('click', () => {
    const picked = selectedItems();
    if (!picked.length) { toast('请先选择要购买的商品'); return; }
    if (!address) {
      toast('请先选择收货地址');
      openAddressPicker();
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
        addressId: address.addressId,
      });
      if (res.code !== 0) { toast(res.message); return; }

      // 一商品一订单：勾选 N 件会生成 N 笔订单
      const orderNos = res.data.orderNos || [];
      const multi = orderNos.length > 1;
      openModal(`
        <h3>下单成功</h3>
        <p>${multi
          ? `已生成 <b>${orderNos.length}</b> 笔订单（每件商品单独成单），状态「待付款」。`
          : `订单号 <b>${orderNos[0]}</b>，状态「待付款」。请尽快完成支付。`}</p>
        <div class="modal-foot">
          <button class="btn btn-ghost" id="mBack">返回首页</button>
          <button class="btn" id="mPay">${multi ? '查看订单' : '去支付'}</button>
        </div>`);
      $('mBack').onclick = () => (location.href = 'home.html');
      $('mPay').onclick = () => {
        location.href = multi ? 'order.html?view=buyer' : 'order.html?no=' + orderNos[0];
      };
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
  loadAddresses();
  load();

  if ((location.hash || '').indexOf('confirm') >= 0) {
    setTimeout(() => $('btnCheckout').click(), 600);
  }
})();
