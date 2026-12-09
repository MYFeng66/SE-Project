/* ==========================================================
   region-picker.js —— 省 / 市 / 区县 / 街道 级联选择
   数据源：高德行政区查询 AMap.DistrictSearch，按级懒加载并缓存
   用法：RegionPicker.open({ onPick: (regionText) => {} })
   依赖：js/map-key.js、js/map-secret.js、js/map-picker.js
   ========================================================== */
(function (global) {
  'use strict';

  const LEVEL_LABELS = ['省份', '城市', '区/县', '街道/镇'];
  const CHINA_ADCODE = '100000';

  let overlay = null;
  let tabsEl = null;
  let listEl = null;
  let doneBtn = null;

  let onPickCb = null;
  let path = [];        // 已选链路 [{ adcode, name, level }]
  let current = 0;      // 正在展示的层级 0~3
  let options = [];     // 当前层级候选
  let seq = 0;          // 丢弃过期请求
  const cache = {};     // adcode:level → 下级列表

  const esc = (s) => String(s == null ? '' : s).replace(/[&<>"']/g, (c) => (
    { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]
  ));

  function ensureOverlay() {
    if (overlay) return;

    overlay = document.createElement('div');
    overlay.className = 'region-pick';
    overlay.innerHTML = `
      <div class="detail-head">
        <button class="icon-btn" id="regionClose" type="button" aria-label="关闭">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M6 6l12 12M18 6L6 18"></path></svg>
        </button>
        <div class="title-line">选择地区</div>
      </div>
      <div class="region-tabs" id="regionTabs"></div>
      <div class="region-list" id="regionList"></div>
      <div class="region-foot">
        <button class="btn btn-disabled" id="regionDone" type="button" disabled>完成</button>
      </div>`;
    document.body.appendChild(overlay);

    tabsEl = overlay.querySelector('#regionTabs');
    listEl = overlay.querySelector('#regionList');
    doneBtn = overlay.querySelector('#regionDone');

    overlay.querySelector('#regionClose').addEventListener('click', close);
    doneBtn.addEventListener('click', () => {
      if (!path.length) return;
      const text = path.map((p) => p.name).join('');
      const cb = onPickCb;
      close();
      if (cb) cb(text);
    });
    tabsEl.addEventListener('click', (e) => {
      const tab = e.target.closest('[data-i]');
      if (!tab || tab.disabled) return;
      const i = Number(tab.dataset.i);
      if (i === current) return;
      loadLevel(i);
    });
    listEl.addEventListener('click', (e) => {
      const item = e.target.closest('[data-idx]');
      if (!item) return;
      const d = options[Number(item.dataset.idx)];
      if (d) selectOption(d);
    });
    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape' && overlay.classList.contains('show')) close();
    });
  }

  function open(opts) {
    opts = opts || {};
    onPickCb = typeof opts.onPick === 'function' ? opts.onPick : null;

    ensureOverlay();
    path = [];
    current = 0;
    options = [];
    seq++;
    renderTabs();
    paintDone();
    overlay.classList.add('show');

    (async () => {
      try {
        if (!global.AmapPicker) throw new Error('地图组件未加载');
        await global.AmapPicker.load();
        await ensurePlugin();
        await loadLevel(0);
      } catch (e) {
        close();
        if (typeof opts.onError === 'function') opts.onError(e);
        else alert(e.message || String(e));
      }
    })();
  }

  function close() {
    if (overlay) overlay.classList.remove('show');
  }

  function ensurePlugin() {
    return new Promise((resolve) => {
      if (global.AMap && global.AMap.DistrictSearch) return resolve();
      global.AMap.plugin('AMap.DistrictSearch', () => resolve());
    });
  }

  function fetchChildren(adcode, level) {
    const key = adcode + ':' + level;
    if (cache[key]) return Promise.resolve(cache[key]);

    return new Promise((resolve, reject) => {
      const ds = new global.AMap.DistrictSearch({
        level: level,        // 父级行政区的级别，返回其下一级
        subdistrict: 1,
        extensions: 'base',
      });
      ds.search(adcode, (status, result) => {
        if (status === 'complete' && result && result.districtList && result.districtList[0]) {
          const children = result.districtList[0].districtList || [];
          cache[key] = children;
          resolve(children);
        } else {
          reject(new Error('行政区数据加载失败'));
        }
      });
    });
  }

  async function loadLevel(i) {
    current = i;
    path = path.slice(0, i);
    options = [];
    renderTabs();
    paintDone();
    listEl.innerHTML = '<div class="region-tip">加载中…</div>';

    const my = ++seq;
    try {
      let items;
      if (i === 0) {
        items = await fetchChildren(CHINA_ADCODE, 'country');
      } else {
        const p = path[i - 1];
        items = await fetchChildren(p.adcode, p.level);
      }
      if (my !== seq) return;
      options = items;
      renderList();
    } catch (e) {
      if (my !== seq) return;
      if (i === 0) {
        // 个别 Key 不认国家 adcode 时回退按名称查询
        try {
          const items = await fetchChildren('中国', 'country');
          if (my !== seq) return;
          options = items;
          renderList();
          return;
        } catch (e2) { /* 走下面统一失败提示 */ }
      }
      listEl.innerHTML = '<div class="region-tip">加载失败，请检查网络后重试</div>';
    }
  }

  function selectOption(d) {
    path = path.slice(0, current);
    path[current] = { adcode: d.adcode, name: d.name, level: d.level };
    paintDone();
    renderTabs();

    if (current < LEVEL_LABELS.length - 1 && d.level !== 'street') {
      loadLevel(current + 1);
    }
  }

  function renderTabs() {
    tabsEl.innerHTML = LEVEL_LABELS.map((label, i) => {
      const sel = path[i];
      const disabled = i > path.length;
      const cls = i === current ? 'on' : (sel ? 'filled' : '');
      return `<button class="region-tab ${cls}" type="button" data-i="${i}" ${disabled ? 'disabled' : ''}>${sel ? esc(sel.name) : label}</button>`;
    }).join('');
  }

  function renderList() {
    if (!options.length) {
      listEl.innerHTML = '<div class="region-tip">该层级暂无数据，可点击「完成」</div>';
      return;
    }
    listEl.innerHTML = options.map((d, i) => `
      <button class="region-item" type="button" data-idx="${i}">
        ${esc(d.name)}<i>›</i>
      </button>`).join('');
  }

  function paintDone() {
    const ok = path.length > 0;
    doneBtn.disabled = !ok;
    doneBtn.classList.toggle('btn-disabled', !ok);
  }

  global.RegionPicker = { open, close };
})(window);
