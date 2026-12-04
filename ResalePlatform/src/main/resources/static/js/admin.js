/* ==========================================================
   admin.js —— 后台工作台（全部真实接口）
   审核： GET /admin/products?status=PENDING、POST /admin/products/{id}/approve|reject
   举报： GET /admin/reports、POST /admin/reports/{id}/handle|reject
   用户： GET /admin/users、POST /admin/users/{id}/ban|unban
   申诉： GET /admin/appeals、POST /admin/appeals/{id}/audit
   统计： GET /admin/stats    日志： GET /admin/logs
   邀请码：GET/POST /admin/invites
   工单： GET /cs/tickets、POST /cs/tickets/{id}/reply|forward（客服）
   订单： GET /orders/{orderNo}（客服只读）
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
  let role = hash.indexOf('cs') >= 0 ? 'CUSTOMER_SERVICE' : 'ADMIN';
  let me = null;
  let current = null;

  const MENUS = {
    ADMIN: [
      { k: 'audit',   t: '商品审核' },
      { k: 'govern',  t: '举报与封禁' },
      { k: 'appeal',  t: '申诉审核' },
      { k: 'stats',   t: '统计看板' },
      { k: 'logs',    t: '操作日志' },
      { k: 'invites', t: '账号与邀请码' },
    ],
    CUSTOMER_SERVICE: [
      { k: 'tickets', t: '用户工单' },
      { k: 'orderQuery', t: '订单查询' },
    ],
  };

  const STATUS_TEXT = {
    DRAFT: '草稿', PENDING: '待审核', PUBLISHED: '在售', SOLD_OUT: '已售罄',
    OFFLINE: '已下架', DELETED: '已删除',
  };
  const ORDER_TEXT = {
    UNPAID: '待付款', PAID: '已付款', SHIPPED: '已发货', FINISHED: '已完成',
    TO_REVIEW: '待评价', REVIEWED: '已评价', CANCELLED: '已取消',
    REFUNDING: '退款中', REFUNDED: '已退款',
  };

  function toast(msg, ms) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), ms || 2200);
  }
  function openModal(html) { el.modal.innerHTML = html; el.mask.classList.add('show'); }
  function closeModal() { el.mask.classList.remove('show'); }
  el.mask.addEventListener('click', (e) => { if (e.target === el.mask) closeModal(); });

  const fmt = (t) => (t || '').replace('T', ' ').slice(0, 16);
  const maskPhone = (p) => (p && p.length === 11 ? p.slice(0, 3) + '****' + p.slice(7) : p || '—');
  const statCard = (k, v, cls) => `<div class="stat-card"><div class="k">${k}</div><div class="v ${cls || ''}">${v}</div></div>`;

  /* ---------- 初始化：拉当前登录人，决定菜单 ---------- */
  async function boot() {
    const res = await api.me();
    if (res.code !== 0) return;                 // api.js 已处理跳登录
    me = res.data;
    role = me.role === 'ADMIN' ? 'ADMIN' : 'CUSTOMER_SERVICE';

    const isAdmin = role === 'ADMIN';
    el.roleText.textContent = isAdmin ? '管理员' : '客服（管理员下级）';
    el.roleName.textContent = me.nickname || (isAdmin ? '管理员' : '客服');
    el.roleBadge.textContent = isAdmin ? '管理员' : '客服';
    el.userAv.textContent = (me.nickname || (isAdmin ? '管' : '客')).slice(0, 1);

    const initial = ['govern', 'appeal', 'stats', 'logs', 'invites', 'tickets', 'orderQuery']
      .find((k) => hash.indexOf(k) >= 0);
    current = initial || MENUS[role][0].k;

    renderNav();
    renderPage();
    loadTodayInfo();
  }

  async function loadTodayInfo() {
    const res = await api.adminStats();
    if (res.code === 0) {
      el.todayInfo.textContent = `待审核 ${res.data.pendingProducts} · 封禁 ${res.data.bannedUsers}`;
    } else {
      el.todayInfo.textContent = '';
    }
  }

  function renderNav() {
    el.sideNav.innerHTML = MENUS[role].map((m) => `
      <button class="side-item${m.k === current ? ' on' : ''}" data-k="${m.k}">${m.t}</button>`).join('');
  }
  el.sideNav.addEventListener('click', (e) => {
    const b = e.target.closest('.side-item');
    if (!b) return;
    current = b.dataset.k;
    renderNav();
    renderPage();
  });

  function renderPage() {
    const MENU = MENUS[role].find((m) => m.k === current);
    el.pageTitle.textContent = MENU ? MENU.t : '';
    ({ audit: pageAudit, govern: pageGovern, appeal: pageAppeal, stats: pageStats,
       logs: pageLogs, invites: pageInvites, tickets: pageTickets, orderQuery: pageOrderQuery }[current] || (() => {}))();
  }

  /* ==================== 商品审核 ==================== */
  async function pageAudit() {
    el.content.innerHTML = '<div class="card-d"><p class="hint">加载中…</p></div>';
    const [list, stats] = await Promise.all([
      api.pendingProducts('PENDING'),
      api.adminStats(),
    ]);

    if (list.code !== 0) {
      el.content.innerHTML = `<div class="card-d"><p class="hint">${list.message}</p></div>`;
      return;
    }
    const rows = list.data.list || [];

    el.content.innerHTML = `
      <div class="stat-grid" style="grid-template-columns:repeat(3,1fr);margin-bottom:18px">
        ${statCard('待审核商品', rows.length, 'purple')}
        ${statCard('累计驳回', stats.code === 0 ? stats.data.rejected : '—')}
        ${statCard('已处理举报', stats.code === 0 ? stats.data.reportsHandled : '—')}
      </div>
      <div class="card-d">
        <h3>待审核列表</h3>
        <p class="hint">审核通过后立即上架；驳回必须填写原因，卖家修改后可重新提交</p>
        <div id="auditList">
          ${rows.length ? rows.map(auditRow).join('') : '<div class="empty" style="padding:40px 0"><p>没有待审核商品</p></div>'}
        </div>
      </div>`;

    document.querySelectorAll('[data-view]').forEach((b) => {
      b.onclick = () => viewAudit(b.dataset.view);
    });

    document.querySelectorAll('[data-approve]').forEach((b) => {
      b.onclick = async () => {
        const res = await api.auditProduct(b.dataset.approve, 'approve');
        if (res.code !== 0) { toast(res.message); return; }
        toast('已通过，商品已上架');
        await pageAudit();
        loadTodayInfo();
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
          const res = await api.auditProduct(b.dataset.reject, 'reject', reason);
          if (res.code !== 0) { toast(res.message); return; }
          closeModal();
          toast('已驳回，原因已通知卖家');
          await pageAudit();
        };
      };
    });
  }

  function auditRow(p) {
    return `
      <div class="audit-item">
        <div class="audit-thumb">${p.cover ? `<img src="${p.cover}" alt="" style="width:100%;height:100%;object-fit:cover;border-radius:10px">` : '📦'}</div>
        <div class="audit-main">
          <div class="audit-title">${p.title}</div>
          <div class="audit-meta">
            <span>卖家 ${p.seller || '—'}</span><span>¥${p.price}</span>
            <span>${p.category || '—'}</span><span>提交于 ${fmt(p.time)}</span>
          </div>
        </div>
        <div class="audit-actions">
          <button class="btn-s" data-view="${p.id}">详情</button>
          <button class="btn-s" data-reject="${p.id}">驳回</button>
          <button class="btn-s solid" data-approve="${p.id}">通过</button>
        </div>
      </div>`;
  }

  /* ---------- 审核单详情：GET /products/{id} ---------- */
  async function viewAudit(id) {
    openModal('<p class="hint">加载中…</p>');
    const res = await api.getProduct(id);
    if (res.code !== 0) {
      openModal(`<h3>无法查看详情</h3><p>${res.message || '加载失败'}</p>
        <div class="modal-foot"><button class="btn btn-ghost" id="mClose">关闭</button></div>`);
      $('mClose').onclick = closeModal;
      return;
    }
    const p = res.data;
    const imgs = (p.images || []).map((u) => `<img src="${u}" alt="" style="width:100%;height:100%;object-fit:cover">`).join('')
      || `<span style="font-size:40px">📦</span>`;
    openModal(`
      <h3>商品详情</h3>
      <div class="audit-detail-imgs">${imgs}</div>
      <div class="kv"><span>标题</span><b>${p.title}</b></div>
      <div class="kv"><span>价格</span><b>¥${p.price}</b></div>
      <div class="kv"><span>分类</span><b>${p.categoryText || p.category || '—'}</b></div>
      <div class="kv"><span>卖家</span><b>${p.seller || '—'}</b></div>
      <div class="kv"><span>状态</span><b>${STATUS_TEXT[p.status] || p.status}</b></div>
      <div class="kv" style="align-items:flex-start"><span>描述</span>
        <b style="white-space:pre-wrap;text-align:right;max-width:70%">${p.description || '—'}</b></div>
      <div class="modal-foot" style="margin-top:16px">
        <button class="btn btn-ghost" id="mClose">关闭</button>
      </div>`);
    $('mClose').onclick = closeModal;
  }

  /* ==================== 举报与封禁 ==================== */
  async function pageGovern() {
    el.content.innerHTML = '<div class="card-d"><p class="hint">加载中…</p></div>';
    const [reports, users] = await Promise.all([
      api.adminReports('PENDING'),
      api.adminUsers(null, 'USER'),
    ]);

    const rlist = reports.code === 0 ? (reports.data || []) : [];
    const ulist = users.code === 0 ? (users.data || []) : [];

    el.content.innerHTML = `
      <div class="card-d">
        <h3>待处理举报</h3>
        <p class="hint">处理动作会写操作日志；商品类举报可直接跳转下架</p>
        <table class="table">
          <thead><tr><th>对象类型</th><th>对象 id</th><th>理由</th><th>举报人</th><th>时间</th><th style="width:220px">操作</th></tr></thead>
          <tbody>
            ${rlist.length ? rlist.map((r) => `<tr>
              <td><b>${r.targetType === 'USER' ? '用户' : '商品'}</b></td>
              <td>#${r.targetId}</td>
              <td>${r.reason || ''}</td>
              <td>${r.reporterId}</td>
              <td>${fmt(r.createTime)}</td>
              <td>
                ${r.targetType === 'PRODUCT' ? `<button class="btn-s" data-offline="${r.targetId}">下架商品</button>` : ''}
                <button class="btn-s" data-rejrep="${r.reportId}">驳回</button>
                <button class="btn-s solid" data-okrep="${r.reportId}">标记已处理</button>
              </td>
            </tr>`).join('') : '<tr><td colspan="6" style="text-align:center;color:var(--c-text-3)">没有待处理举报</td></tr>'}
          </tbody>
        </table>
      </div>
      <div class="card-d">
        <h3>用户与封禁</h3>
        <p class="hint">封禁后该用户无法登录，其商品需另行下架处理</p>
        <table class="table">
          <thead><tr><th>手机号</th><th>昵称</th><th>角色</th><th>状态</th><th style="width:160px">操作</th></tr></thead>
          <tbody>
            ${ulist.length ? ulist.map((u) => `<tr>
              <td>${maskPhone(u.phone)}</td><td>${u.nickname || '—'}</td><td>${u.role}</td>
              <td>${u.accountStatus === 'BANNED'
                ? '<span class="badge gray">已封禁</span>'
                : '<span class="badge green">正常</span>'}</td>
              <td>${u.accountStatus === 'BANNED'
                ? `<button class="btn-s" data-unban="${u.userId}">解封</button>`
                : `<button class="btn-s" data-ban="${u.userId}">封禁</button>`}</td>
            </tr>`).join('') : '<tr><td colspan="5" style="text-align:center;color:var(--c-text-3)">没有用户</td></tr>'}
          </tbody>
        </table>
      </div>`;

    document.querySelectorAll('[data-okrep]').forEach((b) => {
      b.onclick = async () => {
        const res = await api.handleReport(b.dataset.okrep, '举报成立，已处理');
        toast(res.code === 0 ? '已标记为已处理' : res.message);
        if (res.code === 0) await pageGovern();
      };
    });
    document.querySelectorAll('[data-rejrep]').forEach((b) => {
      b.onclick = async () => {
        const res = await api.rejectReport(b.dataset.rejrep, '举报不成立');
        toast(res.code === 0 ? '已驳回该举报' : res.message);
        if (res.code === 0) await pageGovern();
      };
    });
    document.querySelectorAll('[data-offline]').forEach((b) => {
      b.onclick = async () => {
        const res = await api.adminOfflineProduct(b.dataset.offline);
        toast(res.code === 0 ? '商品已下架' : res.message);
        if (res.code === 0) { await pageGovern(); loadTodayInfo(); }
      };
    });
    document.querySelectorAll('[data-ban]').forEach((b) => {
      b.onclick = () => {
        openModal(`<h3>封禁账号</h3>
          <p>封禁原因会展示给用户，<b>必填</b>。</p>
          <div class="addr-field"><textarea id="bnText" rows="3" placeholder="例如：发布违禁商品"></textarea></div>
          <div class="field-error" id="bnErr">封禁必须填写原因</div>
          <div class="modal-foot" style="margin-top:16px">
            <button class="btn btn-ghost" id="mC">取消</button><button class="btn" id="mOk">确认封禁</button>
          </div>`);
        $('mC').onclick = closeModal;
        $('mOk').onclick = async () => {
          const reason = $('bnText').value.trim();
          if (!reason) { $('bnErr').classList.add('show'); return; }
          const res = await api.banUser(b.dataset.ban, reason);
          if (res.code !== 0) { toast(res.message); return; }
          closeModal(); toast('已封禁');
          await pageGovern(); loadTodayInfo();
        };
      };
    });
    document.querySelectorAll('[data-unban]').forEach((b) => {
      b.onclick = async () => {
        const res = await api.unbanUser(b.dataset.unban);
        toast(res.code === 0 ? '已解封' : res.message);
        if (res.code === 0) { await pageGovern(); loadTodayInfo(); }
      };
    });
  }

  /* ==================== 申诉审核 ==================== */
  async function pageAppeal() {
    el.content.innerHTML = '<div class="card-d"><p class="hint">加载中…</p></div>';
    const res = await api.appeals('PENDING');
    const list = res.code === 0 ? (res.data || []) : [];

    const TEXT = { PENDING: '待处理', AGREED: '已通过', REJECTED: '已驳回' };
    el.content.innerHTML = `
      <div class="card-d">
        <h3>解封申诉</h3>
        <p class="hint">审核通过后自动解封该账号；驳回则保持封禁</p>
        <table class="table">
          <thead><tr><th>用户 id</th><th>申诉理由</th><th>提交时间</th><th>状态</th><th style="width:200px">操作</th></tr></thead>
          <tbody>
            ${list.length ? list.map((a) => `<tr>
              <td>${a.userId}</td>
              <td style="max-width:360px">${a.reason || ''}</td>
              <td>${fmt(a.createTime)}</td>
              <td><span class="badge orange">${TEXT[a.status] || a.status}</span></td>
              <td>
                <button class="btn-s" data-appeal="no" data-id="${a.appealId}">驳回</button>
                <button class="btn-s solid" data-appeal="yes" data-id="${a.appealId}">通过解封</button>
              </td>
            </tr>`).join('') : '<tr><td colspan="5" style="text-align:center;color:var(--c-text-3)">没有待处理申诉</td></tr>'}
          </tbody>
        </table>
      </div>`;

    document.querySelectorAll('[data-appeal]').forEach((b) => {
      b.onclick = async () => {
        const agree = b.dataset.appeal === 'yes';
        const res2 = await api.auditAppeal(b.dataset.id, agree, agree ? '申诉成立' : '申诉不成立');
        toast(res2.code === 0 ? (agree ? '已通过申诉，账号已解封' : '已驳回申诉') : res2.message);
        if (res2.code === 0) await pageAppeal();
      };
    });
  }

  /* ==================== 统计看板 ==================== */
  async function pageStats() {
    el.content.innerHTML = '<div class="card-d"><p class="hint">加载中…</p></div>';
    const res = await api.adminStats();
    if (res.code !== 0) {
      el.content.innerHTML = `<div class="card-d"><p class="hint">${res.message}</p></div>`;
      return;
    }
    const s = res.data;
    el.content.innerHTML = `
      <div class="stat-grid">
        ${statCard('待审核商品', s.pendingProducts, 'purple')}
        ${statCard('被驳回商品', s.rejected)}
        ${statCard('举报已处理', s.reportsHandled)}
        ${statCard('封禁账号', s.bannedUsers)}
      </div>
      <div class="card-d">
        <h3>口径说明</h3>
        <p class="hint">以上四项来自后端 <code>GET /admin/stats</code> 实时统计。</p>
      </div>`;
  }

  /* ==================== 操作日志 ==================== */
  async function pageLogs() {
    el.content.innerHTML = '<div class="card-d"><p class="hint">加载中…</p></div>';
    const res = await api.adminLogs();
    const rows = res.code === 0 ? (res.data || []) : [];

    el.content.innerHTML = `
      <div class="card-d">
        <h3>操作日志</h3>
        <p class="hint">记录操作人、角色、类型、对象与结果，只增不改</p>
        <table class="table">
          <thead><tr><th>时间</th><th>操作人</th><th>角色</th><th>操作类型</th><th>对象</th><th>结果</th></tr></thead>
          <tbody>
            ${rows.length ? rows.map((l) => `<tr>
              <td>${fmt(l.operateTime)}</td>
              <td>${l.operatorId}</td>
              <td>${l.operatorRole || '—'}</td>
              <td><b>${l.operateType}</b></td>
              <td>${l.targetId != null ? '#' + l.targetId : '—'}</td>
              <td><span class="badge ${l.result === 'SUCCESS' ? 'green' : 'gray'}">${l.result === 'SUCCESS' ? '成功' : l.result}</span></td>
            </tr>`).join('') : '<tr><td colspan="6" style="text-align:center;color:var(--c-text-3)">暂无日志</td></tr>'}
          </tbody>
        </table>
      </div>`;
  }

  /* ==================== 账号与邀请码 ==================== */
  async function pageInvites() {
    el.content.innerHTML = '<div class="card-d"><p class="hint">加载中…</p></div>';
    const [invites, staff] = await Promise.all([
      api.invites(),
      api.adminUsers(null, 'CUSTOMER_SERVICE'),
    ]);

    const list = invites.code === 0 ? (invites.data || []) : [];
    const staffList = staff.code === 0 ? (staff.data || []) : [];

    el.content.innerHTML = `
      <div class="card-d">
        <h3>邀请码</h3>
        <p class="hint">客服 / 管理员账号不可公开注册，由邀请码开通；一次性、有有效期</p>
        <div class="audit-actions" style="margin-bottom:16px">
          <button class="btn-s solid" id="genCs">生成客服邀请码</button>
          <button class="btn-s" id="genAdmin">生成管理员邀请码</button>
        </div>
        <table class="table">
          <thead><tr><th>邀请码</th><th>开通角色</th><th>过期时间</th><th>状态</th></tr></thead>
          <tbody>
            ${list.length ? list.map((i) => `<tr>
              <td><b>${i.code}</b></td>
              <td>${i.role === 'ADMIN' ? '管理员' : '客服'}</td>
              <td>${fmt(i.expireTime)}</td>
              <td>${i.used ? '<span class="badge gray">已使用</span>' : '<span class="badge purple">未使用</span>'}</td>
            </tr>`).join('') : '<tr><td colspan="4" style="text-align:center;color:var(--c-text-3)">还没有邀请码</td></tr>'}
          </tbody>
        </table>
      </div>
      <div class="card-d">
        <h3>后台上账号（客服）</h3>
        <table class="table">
          <thead><tr><th>手机号</th><th>昵称</th><th>状态</th><th>操作</th></tr></thead>
          <tbody>
            ${staffList.length ? staffList.map((u) => `<tr>
              <td>${maskPhone(u.phone)}</td><td>${u.nickname || '—'}</td>
              <td>${u.accountStatus === 'BANNED' ? '<span class="badge gray">已封禁</span>' : '<span class="badge green">正常</span>'}</td>
              <td>${u.accountStatus === 'BANNED'
                ? `<button class="btn-s" data-unban="${u.userId}">解封</button>`
                : `<button class="btn-s" data-ban="${u.userId}">封禁</button>`}</td>
            </tr>`).join('') : '<tr><td colspan="4" style="text-align:center;color:var(--c-text-3)">没有客服账号</td></tr>'}
          </tbody>
        </table>
      </div>`;

    $('genCs').onclick = async () => {
      const res = await api.createInvite('CUSTOMER_SERVICE', 24);
      if (res.code !== 0) { toast(res.message); return; }
      toast('已生成客服邀请码：' + res.data.inviteCode);
      await pageInvites();
    };
    $('genAdmin').onclick = async () => {
      const res = await api.createInvite('ADMIN', 24);
      if (res.code !== 0) { toast(res.message); return; }
      toast('已生成管理员邀请码：' + res.data.inviteCode);
      await pageInvites();
    };
    document.querySelectorAll('[data-ban]').forEach((b) => {
      b.onclick = async () => {
        const res = await api.banUser(b.dataset.ban, '后台操作封禁');
        toast(res.code === 0 ? '已封禁' : res.message);
        if (res.code === 0) await pageInvites();
      };
    });
    document.querySelectorAll('[data-unban]').forEach((b) => {
      b.onclick = async () => {
        const res = await api.unbanUser(b.dataset.unban);
        toast(res.code === 0 ? '已解封' : res.message);
        if (res.code === 0) await pageInvites();
      };
    });
  }

  /* ==================== 客服：工单 ==================== */
  async function pageTickets() {
    el.content.innerHTML = '<div class="card-d"><p class="hint">加载中…</p></div>';
    const res = await api.tickets();
    const rows = res.code === 0 ? (res.data.list || []) : [];

    el.content.innerHTML = `
      <div class="card-d">
        <h3>用户工单</h3>
        <p class="hint">客服只能回复与转派，<b>无权下架商品、无权封禁账号</b></p>
        <table class="table">
          <thead><tr><th>工单</th><th>用户</th><th>标题</th><th>时间</th><th>状态</th><th style="width:220px">操作</th></tr></thead>
          <tbody>
            ${rows.length ? rows.map((t) => `<tr>
              <td>#${t.id}</td><td>${t.user}</td><td>${t.content}</td><td>${t.time}</td>
              <td><span class="badge purple">${t.status}</span></td>
              <td><button class="btn-s" data-reply="${t.id}">回复</button>
                  <button class="btn-s solid" data-forward="${t.id}">转派管理员</button></td>
            </tr>`).join('') : '<tr><td colspan="6" style="text-align:center;color:var(--c-text-3)">没有工单</td></tr>'}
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
        $('mOk').onclick = async () => {
          const text = $('rpText').value.trim();
          if (!text) { toast('回复内容不能为空'); return; }
          const res2 = await api.replyTicket(b.dataset.reply, text);
          if (res2.code !== 0) { toast(res2.message); return; }
          closeModal(); toast('已回复用户');
          await pageTickets();
        };
      };
    });
    document.querySelectorAll('[data-forward]').forEach((b) => {
      b.onclick = async () => {
        const res2 = await api.forwardTicket(b.dataset.forward, '需管理员裁决');
        toast(res2.code === 0 ? '已转派给管理员' : res2.message);
        if (res2.code === 0) await pageTickets();
      };
    });
  }

  /* ==================== 客服：订单查询 ==================== */
  function pageOrderQuery() {
    el.content.innerHTML = `
      <div class="card-d">
        <h3>订单查询</h3>
        <p class="hint">客服可查看订单详情用于处理请求，但不可修改订单状态</p>
        <div class="audit-actions" style="margin-bottom:16px">
          <input id="oqNo" placeholder="输入订单号，如 O202611290001"
                 style="padding:8px 12px;border:1px solid var(--c-line);border-radius:10px;min-width:260px">
          <button class="btn-s solid" id="oqGo">查询</button>
        </div>
        <div id="oqResult"></div>
      </div>`;

    const run = async () => {
      const no = $('oqNo').value.trim();
      if (!no) { toast('请输入订单号'); return; }
      $('oqResult').innerHTML = '<p class="hint">查询中…</p>';
      const res = await api.getOrder(no);
      if (res.code !== 0) { $('oqResult').innerHTML = `<p class="hint">${res.message}</p>`; return; }
      const o = res.data;
      const items = o.items || [];
      $('oqResult').innerHTML = `
        <table class="table">
          <thead><tr><th>订单号</th><th>商品</th><th>金额</th><th>状态</th><th>买家</th><th>下单时间</th></tr></thead>
          <tbody><tr>
            <td><b>${o.orderNo}</b></td>
            <td>${items.length ? items[0].title : '—'}</td>
            <td>¥${o.totalAmount}</td>
            <td><span class="badge purple">${ORDER_TEXT[o.status] || o.status}</span></td>
            <td>${o.buyerId}</td>
            <td>${fmt(o.createTime)}</td>
          </tr></tbody>
        </table>
        <p class="hint" style="margin-top:10px">收货信息：${o.receiverName} · ${maskPhone(o.receiverPhone)} · ${o.receiverAddress}</p>`;
    };
    $('oqGo').onclick = run;
    $('oqNo').addEventListener('keydown', (e) => { if (e.key === 'Enter') run(); });
  }

  boot();
})();
