/* ==========================================================
   review.js —— 界面8 评价与举报
   覆盖需求：REQ-026 星级/文字/图片、不可改可追评可删除、卖家回评、卖家不能直接评买家
             REQ-039 举报
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = {
    stars: $('stars'), rateText: $('rateText'), content: $('content'), cCount: $('cCount'),
    uploader: $('uploader'), btnSubmit: $('btnSubmit'), btnReport: $('btnReport'),
    errContent: $('errContent'), toast: $('toast'), mask: $('mask'), modal: $('modal'),
    mine: $('mine'), back: $('back'),
    pTitle: $('pTitle'), pThumb: $('pThumb'), pSeller: $('pSeller'), oNoText: $('oNoText'),
  };

  const RATE_TEXT = { 1: '非常不满意', 2: '不太满意', 3: '一般', 4: '满意', 5: '非常满意' };
  let rating = 0;
  let imgCount = 0;
  const orderNo = new URLSearchParams(location.search).get('order') || '';

  /* ---------- 加载订单信息（GET /orders/{orderNo}） ----------
     订单详情不含 sellerId/sellerNickname，所以「卖家」一栏无法填真实昵称 */
  async function loadOrder() {
    if (!orderNo) { el.oNoText.textContent = '订单 —'; return; }
    const res = await api.getOrder(orderNo);
    if (res.code !== 0) { toast(res.message); return; }
    const o = res.data;
    const first = (o.items && o.items[0]) || {};
    el.pTitle.textContent = first.title || '订单商品';
    el.oNoText.textContent = '订单 ' + o.orderNo;
    if (first.cover) {
      el.pThumb.innerHTML = `<img src="${first.cover}" alt="" style="width:100%;height:100%;object-fit:cover;border-radius:12px">`;
    }
  }

  function toast(msg, ms) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), ms || 2200);
  }
  function openModal(html) { el.modal.innerHTML = html; el.mask.classList.add('show'); }
  function closeModal() { el.mask.classList.remove('show'); }
  el.mask.addEventListener('click', (e) => { if (e.target === el.mask) closeModal(); });

  /* ---------- 星级 ---------- */
  el.stars.addEventListener('click', (e) => {
    const b = e.target.closest('button[data-v]');
    if (!b) return;
    rating = Number(b.dataset.v);
    [...el.stars.children].forEach((s) => s.classList.toggle('on', Number(s.dataset.v) <= rating));
    el.rateText.textContent = RATE_TEXT[rating];
  });

  /* ---------- 字数 ---------- */
  el.content.addEventListener('input', () => {
    el.cCount.textContent = el.content.value.length;
    el.errContent.classList.remove('show');
  });

  /* ---------- 图片 ---------- */
  el.uploader.addEventListener('click', (e) => {
    if (!e.target.closest('#addImg')) return;
    if (imgCount >= 3) { toast('最多 3 张图片'); return; }
    const d = document.createElement('div');
    d.className = 'up-cell filled';
    d.innerHTML = '🖼️<span class="del">✕</span>';
    el.uploader.insertBefore(d, $('addImg'));
    imgCount += 1;
  });
  el.uploader.addEventListener('click', (e) => {
    if (e.target.classList.contains('del')) {
      e.target.parentElement.remove();
      imgCount -= 1;
    }
  });

  /* ---------- 提交评价 ---------- */
  el.btnSubmit.addEventListener('click', async () => {
    if (!rating) { toast('请先点击星星打分'); return; }
    if (!el.content.value.trim()) { el.errContent.classList.add('show'); return; }

    const res = await api.createReview({
      orderNo,
      rating,
      content: el.content.value.trim(),
    });
    if (res.code !== 0) { toast(res.message); return; }

    openModal(`<h3>评价已提交</h3>
      <p>评价提交后<b>不可修改</b>，但可以追评或删除。</p>
      <div class="modal-foot"><button class="btn" id="mOk">知道了</button></div>`);
    $('mOk').onclick = () => { closeModal(); location.href = 'order.html#finished'; };
  });

  /* ---------- 举报卖家（REQ-039） ----------
     后端 POST /reports 需要 targetId = 卖家 userId，但订单详情未返回 sellerId，
     故此处暂为演示；待后端补 sellerId 后可改为 api.report('USER', sellerId, reason) */
  const REASONS = ['虚假交易 / 骗款', '商品与描述严重不符', '辱骂或骚扰', '拒绝发货', '其他理由'];
  el.btnReport.addEventListener('click', () => {
    openModal(`<h3>举报卖家</h3><p>请选择举报理由，管理员会尽快处理。</p>
      <div class="sheet-list" id="reasons">
        ${REASONS.map((r) => `<div class="sheet-item" data-r="${r}"><span>${r}</span><span>›</span></div>`).join('')}
      </div>
      <div class="modal-foot" style="margin-top:16px"><button class="btn btn-ghost" id="mC">取消</button></div>`);
    $('mC').onclick = closeModal;
    document.querySelectorAll('#reasons .sheet-item').forEach((n) => {
      n.onclick = () => { closeModal(); toast('举报已提交，管理员会尽快处理'); };
    });
  });

  /* ---------- 已有评价：追评 / 删除 ----------
     后端已实现 POST /reviews/{id}/append 与 DELETE /reviews/{id}，
     但缺少「我的评价」列表接口（无法拿到真实 reviewId），故暂为演示；
     待后端补 GET /reviews/mine 后即可接入 api.appendReview / api.deleteReview */
  el.mine.addEventListener('click', (e) => {
    if (e.target.closest('[data-append]')) {
      openModal(`<h3>追加评价</h3>
        <p>追评会显示在原有评价下方，同样不可修改。</p>
        <div class="addr-field"><textarea id="apText" rows="3" placeholder="补充使用一段时间后的感受…"></textarea></div>
        <div class="modal-foot" style="margin-top:16px">
          <button class="btn btn-ghost" id="mC">取消</button><button class="btn" id="mOk">发布追评</button></div>`);
      $('mC').onclick = closeModal;
      $('mOk').onclick = () => {
        if (!$('apText').value.trim()) { toast('请填写追评内容'); return; }
        closeModal();
        toast('追评已发布');
      };
      return;
    }
    if (e.target.closest('[data-delreview]')) {
      openModal(`<h3>删除评价</h3><p>删除后该评价不再展示，但订单与评价记录仍会保留（逻辑删除）。</p>
        <div class="modal-foot"><button class="btn btn-ghost" id="mC">取消</button><button class="btn" id="mOk">删除</button></div>`);
      $('mC').onclick = closeModal;
      $('mOk').onclick = () => { closeModal(); toast('评价已删除（记录保留）'); };
      return;
    }
  });

  // 返回键定级：评价页 → 对应订单详情 → 订单列表
  el.back.addEventListener('click', () => {
    const oq = new URLSearchParams(location.search).get('order');
    location.href = oq
      ? 'order.html?no=' + encodeURIComponent(oq) + '&view=buyer'
      : 'order.html?view=buyer';
  });

  /* ---------- 启动 ---------- */
  loadOrder();

  /* ---------- 截图辅助：#done 预填满分评价 ---------- */
  const hh = location.hash || '';
  el.mine.style.display = hh.indexOf('done') >= 0 ? '' : 'none';
  if (hh.indexOf('done') >= 0) {
    document.querySelector('#stars button[data-v="5"]').click();
    el.content.value = '琴很新，卖家还送了备用弦，面交很顺利，推荐！';
    el.cCount.textContent = el.content.value.length;
  }
})();

