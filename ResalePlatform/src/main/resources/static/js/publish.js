/* ==========================================================
   publish.js —— 界面4 商品发布与草稿
   覆盖需求：REQ-005 草稿 / REQ-006 提交审核 / REQ-007 驳回原因回显
             REQ-009 修改已上架需重审 / REQ-011 分类必选单选
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = {
    headTitle: $('headTitle'), title: $('title'), desc: $('desc'), price: $('price'),
    descCount: $('descCount'), catGrid: $('catGrid'), uploader: $('uploader'),
    btnDraft: $('btnDraft'), btnSubmit: $('btnSubmit'), btnDraftTop: $('btnDraftTop'),
    rejectNotice: $('rejectNotice'), editNotice: $('editNotice'), back: $('back'),
    errTitle: $('errTitle'), errPrice: $('errPrice'), errCat: $('errCat'),
    toast: $('toast'), mask: $('mask'), modal: $('modal'),
  };

  const CATS = [
    ['TEXTBOOK', '教材教辅'], ['ELECTRONICS', '电子设备'],
    ['DAILY_GOODS', '生活用品'], ['BIKE', '自行车与代步'],
    ['CLOTHING', '衣物鞋帽'], ['SPORTS', '运动器材'],
    ['INSTRUMENT', '乐器'], ['OTHER', '其他'],
  ];

  const state = { category: '', images: 2, mode: 'create' };

  /* ---------- 分类：8 格单选 ---------- */
  el.catGrid.innerHTML = CATS.map(
    ([k, v]) => `<button class="cat-cell" type="button" data-cat="${k}">${v}</button>`
  ).join('');
  el.catGrid.addEventListener('click', (e) => {
    const btn = e.target.closest('.cat-cell');
    if (!btn) return;
    state.category = btn.dataset.cat;
    [...el.catGrid.children].forEach((b) => b.classList.toggle('on', b === btn));
    el.errCat.classList.remove('show');
    el.catGrid.classList.remove('error');
  });

  /* ---------- 描述字数 ---------- */
  el.desc.addEventListener('input', () => {
    el.descCount.textContent = el.desc.value.length;
  });

  /* ---------- 图片上传（演示：点 + 加一张占位图） ---------- */
  el.uploader.addEventListener('click', (e) => {
    const del = e.target.closest('.del');
    if (del) {
      del.parentElement.remove();
      state.images -= 1;
      return;
    }
    if (e.target.closest('#addImg')) {
      if (state.images >= 6) { toast('最多 6 张图片'); return; }
      const cell = document.createElement('div');
      cell.className = 'up-cell filled';
      cell.textContent = '🖼️';
      cell.innerHTML += '<span class="del">✕</span>';
      el.uploader.insertBefore(cell, $('addImg'));
      state.images += 1;
    }
  });

  /* ---------- 工具 ---------- */
  function toast(msg, ms) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), ms || 2200);
  }
  function openModal(html) { el.modal.innerHTML = html; el.mask.classList.add('show'); }
  function closeModal() { el.mask.classList.remove('show'); }
  el.mask.addEventListener('click', (e) => { if (e.target === el.mask) closeModal(); });

  /* ---------- 校验（规则前置，错误就近） ---------- */
  function validate() {
    let ok = true;

    if (!el.title.value.trim()) {
      el.errTitle.classList.add('show');
      el.title.classList.add('error');
      ok = false;
    } else {
      el.errTitle.classList.remove('show');
      el.title.classList.remove('error');
    }

    const price = parseFloat(el.price.value);
    if (!(price > 0)) {
      el.errPrice.classList.add('show');
      el.price.classList.add('error');
      ok = false;
    } else {
      el.errPrice.classList.remove('show');
      el.price.classList.remove('error');
    }

    // REQ-011：分类必选且单选，未选不允许提交
    if (!state.category) {
      el.errCat.classList.add('show');
      el.catGrid.classList.add('error');
      ok = false;
    } else {
      el.errCat.classList.remove('show');
      el.catGrid.classList.remove('error');
    }
    return ok;
  }

  function payload() {
    return {
      title: el.title.value.trim(),
      description: el.desc.value.trim(),
      price: parseFloat(el.price.value),
      category: state.category,
      images: state.images,
    };
  }

  /* ---------- 保存草稿（REQ-005） ---------- */
  el.btnDraft.addEventListener('click', async () => {
    if (!el.title.value.trim()) { el.errTitle.classList.add('show'); el.title.classList.add('error'); return; }
    const res = await mock.saveProductDraft(payload());
    toast(res.code === 0 ? '已保存到草稿箱，仅自己可见' : res.message);
  });

  /* ---------- 提交审核（REQ-006） ---------- */
  el.btnSubmit.addEventListener('click', () => {
    if (!validate()) {
      toast('请先补全必填项');
      return;
    }
    openModal(`
      <h3>提交审核</h3>
      <p>提交后商品进入「待审核」，管理员审核通过才会对外展示；驳回时会给出原因，可修改后重新提交。</p>
      <div class="modal-foot">
        <button class="btn btn-ghost" id="mCancel">再改改</button>
        <button class="btn" id="mOk">确认提交</button>
      </div>`);
    $('mCancel').onclick = closeModal;
    $('mOk').onclick = async () => {
      closeModal();
      const res = await mock.submitProduct(payload());
      if (res.code !== 0) { toast(res.message); return; }
      openModal(`
        <h3>已提交审核</h3>
        <p>商品状态已变为「待审核」，可在「我的商品 → 待审核」查看审核进度。</p>
        <div class="modal-foot">
          <button class="btn" id="mGo">去看我的商品</button>
        </div>`);
      $('mGo').onclick = () => (location.href = 'my.html');
    };
  });

  /* ---------- 顶部草稿箱 ---------- */
  el.btnDraftTop.addEventListener('click', () => (location.href = 'my.html'));
  el.back.addEventListener('click', () => (history.length > 1 ? history.back() : (location.href = 'home.html')));

  /* ---------- 演示：#rejected 驳回回显 / #edit 编辑已上架 ---------- */
  const hash = location.hash || '';
  if (hash.indexOf('rejected') >= 0) {
    state.mode = 'edit';
    el.headTitle.textContent = '编辑商品';
    el.title.value = '高等数学 第七版 上下册 九成新';
    el.desc.value = '自用一学期，无笔记无破损，可小刀。';
    el.descCount.textContent = el.desc.value.length;
    el.price.value = '28';
    state.category = 'TEXTBOOK';
    [...el.catGrid.children].forEach((b) => b.classList.toggle('on', b.dataset.cat === 'TEXTBOOK'));
    el.rejectNotice.style.display = 'block';
    el.rejectNotice.innerHTML = '<b>驳回原因：</b>封面图片不清晰，请重新拍摄并上传清晰图片后再次提交。';
  }
  if (hash.indexOf('edit') >= 0 && hash.indexOf('rejected') < 0) {
    state.mode = 'edit';
    el.headTitle.textContent = '编辑商品';
    el.editNotice.style.display = 'block';
    el.title.value = '高等数学 第七版 上下册 九成新';
    el.price.value = '28';
    state.category = 'TEXTBOOK';
    [...el.catGrid.children].forEach((b) => b.classList.toggle('on', b.dataset.cat === 'TEXTBOOK'));
  }

  /* ---------- 演示：#err 触发必填校验并滚动到分类 ---------- */
  if (hash.indexOf('err') >= 0) {
    setTimeout(() => {
      validate();
      el.catGrid.scrollIntoView({ block: 'center' });
    }, 80);
  }
})();
