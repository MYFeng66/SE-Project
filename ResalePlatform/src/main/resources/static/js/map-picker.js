/* ==========================================================
   map-picker.js —— 地图选点（高德 JS API 2.0）
   用法：
     AmapPicker.configured()   // js/map-key.js 是否已填 Key
     AmapPicker.open({ center: [lng, lat], onPick: (p) => {} })
       p = { address, poiName, longitude, latitude }
   说明：拖动地图、中心图钉选点，松手后逆地理编码回填地址；
        地图脚本按需加载且只加载一次，Key 缺失时调用方先用
        configured() 判断并提示。
   ========================================================== */
(function (global) {
  'use strict';

  const DEFAULT_CENTER = [114.3055, 30.5928]; // 默认地图中心（武汉），可改成学校坐标

  let loadPromise = null;
  let overlay = null;
  let map = null;
  let geocoder = null;
  let picked = null;
  let onPickCb = null;
  let regeoSeq = 0;

  function configured() {
    return !!(global.AMAP_KEY && global.AMAP_SECURITY_CODE);
  }

  function loadAmap() {
    if (global.AMap) return Promise.resolve(global.AMap);
    if (!configured()) return Promise.reject(new Error('请先配置高德 Key（js/map-key.js）与安全密钥（js/map-secret.js）'));
    if (loadPromise) return loadPromise;

    global._AMapSecurityConfig = { securityJsCode: global.AMAP_SECURITY_CODE };
    loadPromise = new Promise((resolve, reject) => {
      const s = document.createElement('script');
      s.src = 'https://webapi.amap.com/maps?v=2.0&key=' +
        encodeURIComponent(global.AMAP_KEY) + '&plugin=AMap.Geocoder,AMap.DistrictSearch';
      s.onload = () => (global.AMap ? resolve(global.AMap) : reject(new Error('高德地图加载失败')));
      s.onerror = () => {
        loadPromise = null;
        reject(new Error('高德地图脚本加载失败，请检查网络'));
      };
      document.head.appendChild(s);
    });
    return loadPromise;
  }

  function ensureOverlay() {
    if (overlay) return overlay;

    overlay = document.createElement('div');
    overlay.className = 'map-pick';
    overlay.innerHTML = `
      <div class="detail-head">
        <button class="icon-btn" id="mapBack" type="button" aria-label="关闭">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M6 6l12 12M18 6L6 18"></path></svg>
        </button>
        <div class="title-line">选择位置</div>
      </div>
      <div class="map-pick-map">
        <div id="mapCanvas"></div>
        <div class="map-pick-pin">
          <svg width="34" height="42" viewBox="0 0 24 30"><path d="M12 1C6.2 1 1.5 5.7 1.5 11.5c0 7.8 10.5 17.5 10.5 17.5s10.5-9.7 10.5-17.5C22.5 5.7 17.8 1 12 1z" fill="#FF5B5B" stroke="#fff" stroke-width="1.6"/><circle cx="12" cy="11.5" r="3.8" fill="#fff"/></svg>
        </div>
      </div>
      <div class="map-pick-card">
        <div class="addr-name" id="mapAddrName">拖动地图选择位置</div>
        <div class="addr-text" id="mapAddrText">地图中心点将作为收货位置</div>
        <button class="btn btn-disabled" id="mapOk" type="button" disabled>使用该位置</button>
      </div>`;
    document.body.appendChild(overlay);

    overlay.querySelector('#mapBack').addEventListener('click', close);
    overlay.querySelector('#mapOk').addEventListener('click', () => {
      if (!picked) return;
      const result = picked;
      close();
      if (onPickCb) onPickCb(result);
    });
    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape' && overlay.classList.contains('show')) close();
    });
    return overlay;
  }

  function close() {
    if (overlay) overlay.classList.remove('show');
    picked = null;
  }

  function paintPicked() {
    const nameEl = overlay.querySelector('#mapAddrName');
    const textEl = overlay.querySelector('#mapAddrText');
    const okBtn = overlay.querySelector('#mapOk');
    if (!picked) {
      nameEl.textContent = '拖动地图选择位置';
      textEl.textContent = '地图中心点将作为收货位置';
      okBtn.disabled = true;
      okBtn.classList.add('btn-disabled');
      return;
    }
    nameEl.textContent = picked.poiName || '地图选点';
    textEl.textContent = picked.address;
    okBtn.disabled = false;
    okBtn.classList.remove('btn-disabled');
  }

  function refreshRegeo() {
    if (!map || !geocoder) return;
    const c = map.getCenter();
    const seq = ++regeoSeq;

    picked = null;
    paintPicked();
    overlay.querySelector('#mapAddrText').textContent = '正在获取地址…';

    geocoder.getAddress([c.lng, c.lat], (status, result) => {
      if (seq !== regeoSeq) return; // 拖动过快时丢弃过期回调
      if (status === 'complete' && result && result.regeocode) {
        const rg = result.regeocode;
        const poi = rg.pois && rg.pois.length ? rg.pois[0] : null;
        picked = {
          address: rg.formattedAddress || (poi && poi.name) || '未知位置',
          poiName: poi ? poi.name : '',
          longitude: c.lng,
          latitude: c.lat,
        };
      } else {
        picked = {
          address: c.lng.toFixed(6) + ', ' + c.lat.toFixed(6),
          poiName: '',
          longitude: c.lng,
          latitude: c.lat,
        };
      }
      paintPicked();
    });
  }

  async function open(opts) {
    opts = opts || {};
    try {
      await loadAmap();
    } catch (e) {
      if (typeof opts.onError === 'function') opts.onError(e);
      else alert(e.message || String(e));
      return;
    }

    ensureOverlay();
    onPickCb = typeof opts.onPick === 'function' ? opts.onPick : null;
    picked = null;
    paintPicked();
    overlay.classList.add('show');

    const center = opts.center || DEFAULT_CENTER;
    // 等浮层完成布局后再初始化 / 调整地图尺寸
    setTimeout(() => {
      if (!map) {
        map = new global.AMap.Map('mapCanvas', {
          zoom: 17,
          center,
          viewMode: '2D',
          resizeEnable: true,
        });
        map.on('moveend', refreshRegeo);
        geocoder = new global.AMap.Geocoder({ radius: 200 });
      } else {
        map.setCenter(center);
      }
      map.resize();
      refreshRegeo();
    }, 50);
  }

  global.AmapPicker = { configured, open, close, load: loadAmap };
})(window);
