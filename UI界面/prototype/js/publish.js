/* ==========================================================
   publish.js —— 界面4 商品发布（真实接口）
   流程：选图（本地预览）→ 保存草稿(POST /products)
                       → 提交审核(POST /products + /{id}/submit)
   图片：接口契约要求 POST /upload/image 返回 {url}
        后端未实现时降级为"不带图片发布"，并明确提示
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

  const state = {
    category: '',
    mode: 'create',
    editId: null,
    files: [],       // File 对象
    urls: [],        // 已上传成功的图片地址
  };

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

  el.desc.addEventListener('input', () => { el.descCount.textContent = el.desc.value.length; });

  /* ---------- 选图：真实文件 + 本地预览 ---------- */
  const fileInput = document.createElement('input');
  fileInput.type = 'file';
  fileInput.accept = 'image/*';
  fileInput.multiple = true;
  fileInput.style.display = 'none';
  document.body.appendChild(fileInput);

  el.uploader.addEventListener('click', (e) => {
    const del = e.target.closest('.del');
    if (del) {
      const cell = del.parentElement;
      const idx = Number(cell.dataset.idx);
      state.files.splice(idx, 1);
      renderUploader();
      return;
    }
    if (e.target.closest('#addImg')) fileInput.click();
  });

  fileInput.addEventListener('change', () => {
    const picked = Array.from(fileInput.files || []);
    fileInput.value = '';
    for (const f of picked) {
      if (state.files.length >= 6) { toast('最多 6 张图片'); break; }
      if (!f.type.startsWith('image/')) { toast('只能选择图片文件'); continue; }
      state.files.push(f);
    }
    renderUploader();
  });

  function renderUploader() {
    const cells = state.files.map((f, i) => {
      const src = URL.createObjectURL(f);
      return `<div class="up-cell filled" data-idx="${i}" style="padding:0;overflow:hidden">
        <img src="${src}" alt="" style="width:100%;height:100%;object-fit:cover">
        <span class="del">✕</span>
      </div>`;
    }).join('');
    const addBtn = state.files.length >= 6 ? '' :
      `<div class="up-cell" id="addImg"><span class="plus">+</span><span>添加图片</span></div>`;
    el.uploader.innerHTML = cells + addBtn;
  }

  /* ---------- 上传：POST /upload/image（multipart） ---------- */
  async function uploadImages() {
    const urls = [];
    for (const f of state.files) {
      const fd = new FormData();
      fd.append('file', f);
      let res;
      try {
        const raw = await fetch('/api/upload/image', {
          method: 'POST',
          headers: api.session.token() ? { Authorization: 'Bearer ' + api.session.token() } : {},
          body: fd,
        });
        if (!raw.ok) throw new Error('HTTP ' + raw.status);
        const json = await raw.json();
        if (!json.success) throw new Error(json.errMessage || '上传失败');
        urls.push(json.data.url);
      } catch (err) {
        return { code: -1, message: '图片上传失败：' + err.message, data: { urls } };
      }
    }
    return { code: 0, message: 'ok', data: { urls } };
  }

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

  function toLogin() {
    location.replace('login.html?next=' + encodeURIComponent('publish.html'));
  }

  /* ---------- 校验 ---------- */
  function validate() {
    let ok = true;
    if (!el.title.value.trim()) {
      el.errTitle.classList.add('show'); el.title.classList.add('error'); ok = false;
    } else { el.errTitle.classList.remove('show'); el.title.classList.remove('error'); }

    const price = parseFloat(el.price.value);
    if (!(price > 0)) {
      el.errPrice.classList.add('show'); el.price.classList.add('error'); ok = false;
    } else { el.errPrice.classList.remove('show'); el.price.classList.remove('error'); }

    if (!state.category) {
      el.errCat.classList.add('show'); el.catGrid.classList.add('error'); ok = false;
    } else { el.errCat.classList.remove('show'); el.catGrid.classList.remove('error'); }
    return ok;
  }

  function payload(urls) {
    return {
      title: el.title.value.trim(),
      description: el.desc.value.trim(),
      price: parseFloat(el.price.value),
      category: state.category,
      images: urls || [],
    };
  }

  /* ---------- 保存草稿 ---------- */
  async function saveDraft() {
        if (!el.title.value.trim()) {
      el.errTitle.classList.add('show'); el.title.classList.add('error');
      toast('请先填写商品标题'); return;
    }
    const up = state.files.length ? await uploadImages() : { code: 0, data: { urls: [] } };
    const urls = up.data ? up.data.urls : [];
    if (up.code !== 0) toast(up.message + '，先不带图片保存');

    const res = state.editId
      ? await api.updateProduct(state.editId, payload(urls))
      : await api.saveProductDraft(payload(urls));

    if (res.code !== 0) { toast(res.message); return; }
    toast('已保存到草稿箱，仅自己可见');
    setTimeout(() => (location.href = 'my.html#tab=DRAFT'), 800);
  }

  el.btnDraft.addEventListener('click', saveDraft);

  /* ---------- 提交审核 ---------- */
  el.btnSubmit.addEventListener('click', () => {
        if (!validate()) { toast('请先补全必填项'); return; }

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
      const up = state.files.length ? await uploadImages() : { code: 0, data: { urls: [] } };
      const urls = up.data ? up.data.urls : [];
      if (up.code !== 0) toast(up.message + '，先不带图片提交');

      const res = await api.submitProduct(payload(urls));
      if (res.code !== 0) { toast(res.message); return; }

      openModal(`
        <h3>已提交审核</h3>
        <p>商品状态已变为「待审核」，可在「我的商品 → 待审核」查看审核进度。</p>
        <div class="modal-foot"><button class="btn" id="mGo">去看我的商品</button></div>`);
      $('mGo').onclick = () => (location.href = 'my.html');
    };
  });

  /* ---------- 顶部草稿箱 ---------- */
  el.btnDraftTop.addEventListener('click', () => (location.href = 'my.html#tab=DRAFT'));
  el.back.addEventListener('click', () => (history.length > 1 ? history.back() : (location.href = 'home.html')));

  /* ---------- 编辑模式：#edit&id=xx ---------- */
  const hash = location.hash || '';
  const m = hash.match(/id=(\d+)/);
  if (m) {
    state.mode = 'edit';
    state.editId = Number(m[1]);
    el.headTitle.textContent = '编辑商品';
    el.editNotice.style.display = 'block';
    (async () => {
      const res = await api.getProduct(state.editId);
      if (res.code !== 0) { toast(res.message); return; }
      const p = res.data;
      el.title.value = p.title || '';
      el.desc.value = p.description || '';
      el.descCount.textContent = el.desc.value.length;
      el.price.value = p.price;
      state.category = p.category;
      [...el.catGrid.children].forEach((b) => b.classList.toggle('on', b.dataset.cat === p.category));
      if (p.rejectReason) {
        el.rejectNotice.style.display = 'block';
        el.rejectNotice.innerHTML = '<b>驳回原因：</b>' + p.rejectReason;
      }
    })();
  }

  if (hash.indexOf('err') >= 0) {
    setTimeout(() => { validate(); el.catGrid.scrollIntoView({ block: 'center' }); }, 80);
  }

  renderUploader();
})();
