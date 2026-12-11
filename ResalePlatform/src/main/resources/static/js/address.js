/* ==========================================================
   address.js —— 收货地址簿
   列表：GET /addresses        新增：POST /addresses
   修改：PUT /addresses/{id}    删除：DELETE /addresses/{id}
   设默认：POST /addresses/{id}/default
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = {
    list: $('addrList'), empty: $('addrEmpty'), addFirst: $('addFirst'), btnAdd: $('btnAdd'),
    back: $('back'), toast: $('toast'), mask: $('mask'), modal: $('modal'),
  };

  let cache = [];

  function toast(msg, ms) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), ms || 2000);
  }
  function openModal(html) { el.modal.innerHTML = html; el.mask.classList.add('show'); }
  function closeModal() { el.mask.classList.remove('show'); }
  el.mask.addEventListener('click', (e) => { if (e.target === el.mask) closeModal(); });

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

  async function load() {
    const res = await api.addresses();
    if (res.code !== 0) {
      cache = [];
      render();
      toast(res.message || '加载失败');
      return;
    }
    // 按创建先后（addressId 递增）固定位置，避免后端「默认在前」的排序导致设为默认后置顶
    cache = (res.data || []).map((a) => ({
      addressId: a.addressId,
      name: a.receiverName,
      phone: a.receiverPhone,
      address: a.receiverAddress,
      isDefault: !!a.isDefault,
    })).sort((a, b) => Number(b.addressId) - Number(a.addressId));
    render();
  }

  const find = (id) => cache.find((a) => a.addressId === id);

  function render() {
    el.empty.style.display = cache.length ? 'none' : 'block';
    el.list.innerHTML = cache.map((a) => `
      <div class="row-card">
        <div class="addr-row">
          <div class="addr-icon">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 21s-6-5.2-6-10a6 6 0 1 1 12 0c0 4.8-6 10-6 10z"></path><circle cx="12" cy="11" r="2.2"></circle></svg>
          </div>
          <div class="addr-main">
            <div class="addr-name">${esc(a.name)}
              <span style="font-size:13px;color:var(--c-text-2);font-weight:400">${maskPhone(a.phone)}</span>
              ${a.isDefault ? '<span class="badge purple" style="margin-left:6px">默认</span>' : ''}
            </div>
            <div class="addr-text">${esc(a.address)}</div>
          </div>
        </div>
        <div class="addr-actions">
          ${a.isDefault ? '' : `<button class="btn-s" data-def="${a.addressId}">设为默认</button>`}
          <button class="btn-s" data-edit="${a.addressId}">编辑</button>
          <button class="btn-s" data-del="${a.addressId}">删除</button>
        </div>
      </div>`).join('');
  }

  el.list.addEventListener('click', (e) => {
    const def = e.target.closest('[data-def]');
    if (def) { setDefault(Number(def.dataset.def)); return; }
    const edit = e.target.closest('[data-edit]');
    if (edit) { openForm(find(Number(edit.dataset.edit)) || null); return; }
    const del = e.target.closest('[data-del]');
    if (del) confirmDelete(Number(del.dataset.del));
  });

  async function setDefault(id) {
    const res = await api.setDefaultAddress(id);
    if (res.code !== 0) { toast(res.message); return; }
    toast('已设为默认地址');
    load();
  }

  function confirmDelete(id) {
    const a = find(id);
    if (!a) return;
    openModal(`
      <h3>删除地址</h3>
      <p>确定删除「${esc(a.name)} · ${esc(a.address)}」这条收货地址吗？</p>
      <div class="modal-foot">
        <button class="btn btn-ghost" id="mCancel">取消</button>
        <button class="btn" id="mOk">删除</button>
      </div>`);
    $('mCancel').onclick = closeModal;
    $('mOk').onclick = async () => {
      closeModal();
      const res = await api.deleteAddress(id);
      if (res.code !== 0) { toast(res.message); return; }
      toast('已删除');
      load();
    };
  }

  function openForm(item) {
    const editing = !!item;
    openModal(`
      <h3>${editing ? '编辑地址' : '新增地址'}</h3>
      <div class="addr-field"><label>收货人</label><input id="aName" value="${item ? esc(item.name) : ''}" placeholder="如：李同学"></div>
      <div class="addr-field"><label>手机号</label><input id="aPhone" value="${item ? esc(item.phone) : ''}" maxlength="11" placeholder="11 位手机号"></div>
      <div class="addr-field">
        <label>所在地区</label>
        <div class="region-input">
          <input id="aRegion" readonly placeholder="省 / 市 / 区县 / 街道">
          <button class="map-link" id="aRegionBtn" type="button">选择地区</button>
        </div>
      </div>
      <div class="addr-field">
        <label>详细地址</label>
        <textarea id="aAddr" rows="2" placeholder="楼栋、门牌号等，如：东区 3 栋 201">${item ? esc(item.address) : ''}</textarea>
        <button class="map-link" id="aMap" type="button">地图选点</button>
      </div>
      <label class="addr-check"><input type="checkbox" id="aDef" ${(item && item.isDefault) || (!item && !cache.length) ? 'checked' : ''} ${item && item.isDefault ? 'disabled' : ''}> 设为默认地址</label>
      <div class="modal-foot" style="margin-top:16px">
        <button class="btn btn-ghost" id="mCancel">取消</button>
        <button class="btn" id="mOk">保存</button>
      </div>`);
    $('mCancel').onclick = closeModal;
    $('mOk').onclick = async () => {
      const name = $('aName').value.trim();
      const phone = $('aPhone').value.trim();
      const addr = composeAddress($('aRegion').value, $('aAddr').value);
      if (!name || !phone || !addr) { toast('请填写收货人、手机号与地址'); return; }
      if (!/^1\d{10}$/.test(phone)) { toast('请输入 11 位手机号'); return; }

      const payload = {
        receiverName: name,
        receiverPhone: phone,
        receiverAddress: addr,
        isDefault: $('aDef').checked,
      };
      const res = editing ? await api.updateAddress(item.addressId, payload) : await api.createAddress(payload);
      if (res.code !== 0) { toast(res.message); return; }
      closeModal();
      toast(editing ? '地址已更新' : '地址已添加');
      load();
    };
    $('aRegionBtn').onclick = () => pickRegion($('aRegion'));
    $('aMap').onclick = () => pickOnMap($('aRegion'));
  }

  el.btnAdd.addEventListener('click', () => openForm(null));
  el.addFirst.addEventListener('click', () => openForm(null));
  // 返回键定级：地址管理挂在个人中心下
  el.back.addEventListener('click', () => (location.href = 'me.html'));

  load();
})();
