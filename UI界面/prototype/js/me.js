/* ==========================================================
   me.js —— 我的（个人中心）
   接口：GET /auth/me、POST /auth/logout
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = {
    avatar: $('avatar'), nickname: $('nickname'), phone: $('phone'),
    roleBadge: $('roleBadge'), btnLogout: $('btnLogout'), toast: $('toast'),
  };

  const ROLE_TEXT = { USER: '普通用户', CUSTOMER_SERVICE: '客服', ADMIN: '管理员' };

  function toast(msg) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), 2000);
  }

  function maskPhone(p) {
    return p && p.length === 11 ? p.slice(0, 3) + '****' + p.slice(7) : (p || '—');
  }

  async function load() {

    const res = await api.me();
    if (res.code !== 0) {
      toast(res.message || '加载失败');
      setTimeout(() => location.replace('login.html?next=' + encodeURIComponent('me.html')), 800);
      return;
    }
    const d = res.data;
    el.nickname.textContent = d.nickname || '未设置昵称';
    el.phone.textContent = maskPhone(d.phone);
    el.avatar.textContent = (d.nickname || '?').slice(0, 1);
    el.roleBadge.textContent = ROLE_TEXT[d.role] || d.role;
    if (d.accountStatus === 'BANNED') {
      el.roleBadge.className = 'badge gray';
      el.roleBadge.textContent = '已封禁';
    }
  }

  el.btnLogout.addEventListener('click', async () => {
    await api.logout();
    toast('已退出登录');
    setTimeout(() => location.replace('login.html'), 600);
  });

  load();
})();
