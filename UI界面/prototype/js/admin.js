/* ==========================================================
   admin.js —— 界面9 后台工作台（桌面）
   角色：管理员 / 客服，菜单与按钮按角色渲染
   覆盖需求：REQ-007 审核（驳回必填原因）、REQ-027~029 治理与客服权限、
             REQ-033 统计、REQ-034 操作日志、REQ-039 举报、REQ-040 邀请码
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = {
    sideNav: $('sideNav'), content: $('content'), pageTitle: $('pageTitle'),
    roleText: $('roleText'), roleName: $('roleName'), roleBadge: $('roleBadge'),
    userAv: $('userAv'), todayInfo: $('todayInfo'),
    toast: $('toast'), mask: $('mask'), modal: $('modal'),
  };

  const hash = location.hash || '';
  const role = hash.indexOf('cs') >= 0 ? 'CUSTOMER_SERVICE' : 'ADMIN';
  const initialPage = ['govern', 'appeal', 'stats', 'logs', 'invites', 'tickets', 'orderQuery']
    .find((k) => hash.indexOf(k) >= 0);

  /* 菜单：客服只有工单与订单查询（REQ-029：无下架 / 无审核） */
  const MENUS = {
    ADMIN: [
      { k: 'audit',   t: '商品审核', n: 3 },
      { k: 'govern',  t: '举报与封禁', n: 2 },
      { k: 'appeal',  t: '申诉审核' },
      { k: 'stats',   t: '统计看板' },
      { k: 'logs',    t: '操作日志' },
      { k: 'invites', t: '账号与邀请码' },
    ],
    CUSTOMER_SERVICE: [
      { k: 'tickets', t: '用户工单', n: 2 },
      { k: 'orderQuery', t: '订单查询' },
    ],
  };

  let current = initialPage || MENUS[role][0].k;

  function toast(msg, ms) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), ms || 2200);
  }
  function openModal(html) { el.modal.innerHTML = html; el.mask.classList.add('show'); }
  function closeModal() { el.mask.classList.remove('show'); }
  el.mask.addEventListener('click', (e) => { if (e.target === el.mask) closeModal(); });

  /* ---------- 角色信息 ---------- */
  const isAdmin = role === 'ADMIN';
  el.roleText.textContent = isAdmin ? '管理员' : '客服（管理员下级）';
  el.roleName.textContent = isAdmin ? '超级管理员' : '客服小美';
  el.roleBadge.textContent = isAdmin ? '管理员' : '客服';
  el.userAv.textContent = isAdmin ? '管' : '客';
  el.todayInfo.textContent = '2026-10-26 · 今日订单 ' + mock.adminStats.todayOrders;

  /* ---------- 菜单 ---------- */
  function renderNav() {
    el.sideNav.innerHTML = MENUS[role].map((m) => `
      <button class="side-item${m.k === current ? ' on' : ''}" data-k="${m.k}">
        ${m.t}${m.n ? `<span class="n">${m.n}</span>` : ''}
      </button>`).join('');
  }
  el.sideNav.addEventListener('click', (e) => {
    const b = e.target.closest('.side-item');
    if (!b) return;
    current = b.dataset.k;
    renderNav();
    renderPage();
  });

  /* ---------- 页面 ---------- */
  function renderPage() {
    const MENU = MENUS[role].find((m) => m.k === current);
    el.pageTitle.textContent = MENU ? MENU.t : '';

    if (current === 'audit')       return pageAudit();
    if (current === 'govern')      return pageGovern();
    if (current === 'appeal')      return pageAppeal();
    if (current === 'stats')       return pageStats();
    if (current === 'logs')        return pageLogs();
    if (current === 'invites')     return pageInvites();
    if (current === 'tickets')     return pageTickets();
    if (current === 'orderQuery')  return pageOrderQuery();
  }

  /* ---------- 商品审核（REQ-007） ---------- */
  function pageAudit() {
    const list = mock.pendingProducts;
    el.content.innerHTML = `
      <div class="stat-grid" style="grid-template-columns:repeat(4,1fr);margin-bottom:18px">
        ${statCard('待审核商品', list.length, 'purple')}
        ${statCard('今日已通过', 26)}
        ${statCard('今日已驳回', 4)}
        ${statCard('累计下架', 18)}
      </div>
      <div class="card-d">
        <h3>待审核列表</h3>
        <p class="hint">审核通过后商品立即上架；驳回必须填写原因，卖家修改后可重新提交</p>
        <div id="auditList">
          ${list.length ? list.map(auditRow).join('') : '<div class="empty" style="padding:40px 0"><p>没有待审核商品</p></div>'}
        </div>
      </div>`;

    document.querySelectorAll('[data-approve]').forEach((b) => {
      b.onclick = async () => {
        const res = await mock.auditProduct(b.dataset.approve, 'approve');
        if (res.code === 0) { toast('已通过，商品已上架'); renderPage(); }
      };
    });
    document.querySelectorAll('[data-reject]').forEach((b) => {
      b.onclick = () => {
        openModal(`<h3>驳回商品</h3>
          <p>驳回原因会展示给卖家，<b>必须填写</b>。</p>
          <div class="addr-field"><textarea id="rjText" rows="3" placeholder="例如：封面图片不清晰，请重新拍摄"></textarea></div>
          <div class="field-error" id="rjErr">驳回必须填写原因</div>
          <div class="modal-foot" style="margin-top:16px">
            <button class="btn btn-ghost" id="mC">取消</button>
            <button class="btn" id="mOk">确认驳回</button>
          </div>`);
        $('mC').onclick = closeModal;
        $('mOk').onclick = async () => {
          const reason = $('rjText').value.trim();
          if (!reason) { $('rjErr').classList.add('show'); return; }
          const res = await mock.auditProduct(b.dataset.reject, 'reject', reason);
          if (res.code !== 0) { toast(res.message); return; }
          closeModal();
          toast('已驳回，原因已通知卖家');
          renderPage();
        };
      };
    });
  }

  function auditRow(p) {
    return `
      <div class="audit-item">
        <div class="audit-thumb">${p.emoji}</div>
        <div class="audit-main">
          <div class="audit-title">${p.title}</div>
          <div class="audit-meta"><span>卖家 ${p.seller}</span><span>¥${p.price}</span><span>${p.category}</span><span>提交于 ${p.time}</span></div>
        </div>
        <div class="audit-actions">
          <button class="btn-s" data-reject="${p.id}">驳回</button>
          <button class="btn-s solid" data-approve="${p.id}">通过</button>
        </div>
      </div>`;
  }

  /* ---------- 举报与封禁 ---------- */
  function pageGovern() {
    el.content.innerHTML = `
      <div class="card-d">
        <h3>待处理举报</h3>
        <p class="hint">举报成立可下架商品或封禁账号，处理动作会写入操作日志</p>
        <table class="table">
          <thead><tr><th>举报对象</th><th>理由</th><th>举报人</th><th>时间</th><th style="width:200px">操作</th></tr></thead>
          <tbody>
            <tr><td><b>机械键盘 87 键</b></td><td>商品信息虚假</td><td>小周</td><td>10-26 09:40</td>
              <td><button class="btn-s" data-g="dismiss">驳回举报</button> <button class="btn-s solid" data-g="offline">下架商品</button></td></tr>
            <tr><td><b>用户「阿哲」</b></td><td>拒绝发货</td><td>小林</td><td>10-26 10:15</td>
              <td><button class="btn-s" data-g="dismiss">驳回举报</button> <button class="btn-s solid" data-g="ban">封禁账号</button></td></tr>
          </tbody>
        </table>
      </div>
      <div class="card-d">
        <h3>封禁账号</h3>
        <p class="hint">封号后该用户全部商品强制下架（REQ-027）</p>
        <table class="table">
          <thead><tr><th>手机号</th><th>昵称</th><th>封禁时间</th><th>状态</th><th>操作</th></tr></thead>
          <tbody>
            <tr><td>138****0003</td><td>封禁用户</td><td>10-20 14:00</td><td><span class="badge gray">已封禁</span></td>
              <td><button class="btn-s" data-g="unban">解封</button></td></tr>
          </tbody>
        </table>
      </div>`;

    document.querySelectorAll('[data-g]').forEach((b) => {
      b.onclick = () => {
        const M = { dismiss: '已驳回该举报', offline: '已下架商品，相关预约与待付款订单已取消', ban: '已封禁账号，其全部商品已强制下架', unban: '已解封账号' };
        toast(M[b.dataset.g] + '（已写操作日志）');
      };
    });
  }

  /* ---------- 申诉审核 ---------- */
  function pageAppeal() {
    el.content.innerHTML = `
      <div class="card-d">
        <h3>解封申诉</h3>
        <p class="hint">用户被封后可在用户端提交申诉，管理员审核通过即解封</p>
        <table class="table">
          <thead><tr><th>用户</th><th>申诉理由</th><th>提交时间</th><th>状态</th><th style="width:180px">操作</th></tr></thead>
          <tbody>
            <tr><td>138****0003</td><td>账号被盗用发布违规商品，非本人操作</td><td>10-25 20:10</td>
              <td><span class="badge orange">待处理</span></td>
              <td><button class="btn-s" data-a="no">驳回</button> <button class="btn-s solid" data-a="yes">通过解封</button></td></tr>
          </tbody>
        </table>
      </div>`;
    document.querySelectorAll('[data-a]').forEach((b) => {
      b.onclick = () => toast(b.dataset.a === 'yes' ? '已通过申诉，账号已解封' : '已驳回申诉，账号保持封禁');
    });
  }

  /* ---------- 统计看板 ---------- */
  function pageStats() {
    const s = mock.adminStats;
    el.content.innerHTML = `
      <div class="stat-grid">
        ${statCard('待审核商品', s.pendingProducts, 'purple')}
        ${statCard('已驳回', s.rejected)}
        ${statCard('举报已处理', s.reportsHandled)}
        ${statCard('封禁账号', s.bannedUsers)}
        ${statCard('今日订单', s.todayOrders)}
      </div>
      <div class="card-d">
        <h3>平台概览</h3>
        <p class="hint">数据口径：按自然日统计，实时刷新</p>
        <table class="table">
          <thead><tr><th>指标</th><th>今日</th><th>本周</th><th>说明</th></tr></thead>
          <tbody>
            <tr><td><b>新增商品</b></td><td>26</td><td>184</td><td>含草稿与待审核</td></tr>
            <tr><td><b>新增预约</b></td><td>41</td><td>312</td><td>意向购买</td></tr>
            <tr><td><b>成交订单</b></td><td>18</td><td>97</td><td>已完成状态</td></tr>
            <tr><td><b>退款申请</b></td><td>2</td><td>9</td><td>含转客服处理</td></tr>
          </tbody>
        </table>
      </div>`;
  }

  /* ---------- 操作日志（REQ-034） ---------- */
  function pageLogs() {
    const rows = [
      ['10-26 11:42', '管理员', '商品审核通过', '商品 1001'],
      ['10-26 11:20', '管理员', '商品驳回', '商品 1002'],
      ['10-26 10:58', '管理员', '封禁账号', '用户 138****0003'],
      ['10-26 10:15', '客服', '转派退款申诉', '订单 O20261026001'],
      ['10-26 09:30', '系统', '订单自动完成', '订单 O20261025008'],
    ];
    el.content.innerHTML = `
      <div class="card-d">
        <h3>操作日志</h3>
        <p class="hint">记录操作人、角色、类型、对象与结果，日志只增不改</p>
        <table class="table">
          <thead><tr><th>时间</th><th>操作人</th><th>操作类型</th><th>操作对象</th><th>结果</th></tr></thead>
          <tbody>
            ${rows.map((r) => `<tr><td>${r[0]}</td><td>${r[1]}</td><td><b>${r[2]}</b></td><td>${r[3]}</td><td><span class="badge green">成功</span></td></tr>`).join('')}
          </tbody>
        </table>
      </div>`;
  }

  /* ---------- 账号与邀请码（REQ-040） ---------- */
  function pageInvites() {
    el.content.innerHTML = `
      <div class="card-d">
        <h3>账号与邀请码</h3>
        <p class="hint">客服 / 管理员账号不可公开注册，由邀请码开通；邀请码一次性、有有效期</p>
        <div class="audit-actions" style="margin-bottom:16px">
          <button class="btn-s solid" id="genCs">生成客服邀请码</button>
          <button class="btn-s" id="genAdmin">生成管理员邀请码</button>
        </div>
        <table class="table">
          <thead><tr><th>邀请码</th><th>开通角色</th><th>有效期</th><th>状态</th><th>生成人</th></tr></thead>
          <tbody>
            <tr><td><b>K7F2M9QX</b></td><td>客服</td><td>24 小时</td><td><span class="badge purple">未使用</span></td><td>超级管理员</td></tr>
            <tr><td>Q2W8E4RT</td><td>客服</td><td>24 小时</td><td><span class="badge gray">已使用</span></td><td>超级管理员</td></tr>
          </tbody>
        </table>
      </div>
      <div class="card-d">
        <h3>后台上账号</h3>
        <table class="table">
          <thead><tr><th>账号</th><th>角色</th><th>状态</th><th>操作</th></tr></thead>
          <tbody>
            <tr><td>138****0000</td><td>超级管理员</td><td><span class="badge green">正常</span></td><td>—</td></tr>
            <tr><td>138****0001</td><td>客服</td><td><span class="badge green">正常</span></td><td><button class="btn-s" data-g="ban">封禁</button></td></tr>
          </tbody>
        </table>
      </div>`;
    $('genCs').onclick = () => toast('已生成客服邀请码：K7F2M9QX（24 小时有效）');
    $('genAdmin').onclick = () => toast('已生成管理员邀请码（仅超级管理员可生成）');
    document.querySelectorAll('[data-g]').forEach((b) => {
      b.onclick = () => toast('已封禁该账号（已写操作日志）');
    });
  }

  /* ---------- 客服：工单 ---------- */
  function pageTickets() {
    el.content.innerHTML = `
      <div class="card-d">
        <h3>用户工单</h3>
        <p class="hint">客服只能回复与转派，<b>无权下架商品、无权封禁账号</b>（REQ-029）</p>
        <table class="table">
          <thead><tr><th>用户</th><th>问题</th><th>时间</th><th>状态</th><th style="width:220px">操作</th></tr></thead>
          <tbody>
            ${mock.tickets.map((t) => `<tr>
              <td>${t.user}</td><td>${t.content}</td><td>${t.time}</td>
              <td><span class="badge purple">${t.status}</span></td>
              <td><button class="btn-s" data-reply="${t.id}">回复</button>
                  <button class="btn-s solid" data-forward="${t.id}">转派管理员</button></td>
            </tr>`).join('')}
          </tbody>
        </table>
      </div>`;

    document.querySelectorAll('[data-reply]').forEach((b) => {
      b.onclick = () => {
        openModal(`<h3>回复用户</h3>
          <div class="addr-field"><textarea id="rpText" rows="3" placeholder="输入回复内容…"></textarea></div>
          <div class="modal-foot" style="margin-top:16px">
            <button class="btn btn-ghost" id="mC">取消</button><button class="btn" id="mOk">发送</button></div>`);
        $('mC').onclick = closeModal;
        $('mOk').onclick = () => { closeModal(); toast('已回复用户'); };
      };
    });
    document.querySelectorAll('[data-forward]').forEach((b) => {
      b.onclick = () => toast('已转派给管理员处理（客服无最终裁决权）');
    });
  }

  /* ---------- 客服：订单查询 ---------- */
  function pageOrderQuery() {
    el.content.innerHTML = `
      <div class="card-d">
        <h3>订单查询</h3>
        <p class="hint">客服可查看订单用于处理用户请求，但不可修改订单状态</p>
        <table class="table">
          <thead><tr><th>订单号</th><th>商品</th><th>金额</th><th>状态</th><th>操作</th></tr></thead>
          <tbody>
            ${mock.orders.map((o) => `<tr>
              <td><b>${o.orderNo}</b></td><td>${o.title}</td><td>¥${o.price}</td>
              <td><span class="badge ${o.status === 'UNPAID' ? 'orange' : o.status === 'FINISHED' ? 'green' : 'purple'}">${mock.ORDER_TEXT[o.status]}</span></td>
              <td><button class="btn-s" data-view="${o.orderNo}">查看详情</button></td>
            </tr>`).join('')}
          </tbody>
        </table>
      </div>`;
    document.querySelectorAll('[data-view]').forEach((b) => {
      b.onclick = () => toast('（演示）查看订单 ' + b.dataset.view + ' 详情');
    });
  }

  function statCard(k, v, cls) {
    return `<div class="stat-card"><div class="k">${k}</div><div class="v ${cls || ''}">${v}</div></div>`;
  }

  renderNav();
  renderPage();
})();
