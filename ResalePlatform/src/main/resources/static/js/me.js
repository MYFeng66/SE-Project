/* ==========================================================
   me.js —— 我的（个人中心）
   接口：GET /auth/me、POST /auth/profile、POST /auth/logout
         POST /upload/image（头像上传，返回 data.url）
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = {
    avatar: $('avatar'), nickname: $('nickname'), phone: $('phone'),
    roleBadge: $('roleBadge'), editProfile: $('editProfile'),
    btnLogout: $('btnLogout'), toast: $('toast'), mask: $('mask'), modal: $('modal'),
  };

  const ROLE_TEXT = { USER: '普通用户', CUSTOMER_SERVICE: '客服', ADMIN: '管理员' };

  let me = null; // 当前用户资料

  function toast(msg) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), 2000);
  }

  function maskPhone(p) {
    return p && p.length === 11 ? p.slice(0, 3) + '****' + p.slice(7) : (p || '—');
  }

  const ESC = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };
  function esc(s) { return String(s == null ? '' : s).replace(/[&<>"']/g, (c) => ESC[c]); }

  function openModal(html) { el.modal.innerHTML = html; el.mask.classList.add('show'); }
  function closeModal() { el.mask.classList.remove('show'); }
  el.mask.addEventListener('click', (e) => { if (e.target === el.mask) closeModal(); });

  /* ---------- 头像：有地址显示图片，否则显示昵称首字（默认头像） ---------- */
  function paintAvatar(node, p) {
    if (p.avatarUrl) node.innerHTML = '<img src="' + esc(p.avatarUrl) + '" alt="头像">';
    else node.textContent = (p.nickname || '?').slice(0, 1);
  }

  function paintProfile(d) {
    me = d;
    el.nickname.textContent = d.nickname || '未设置昵称';
    el.phone.textContent = maskPhone(d.phone);
    paintAvatar(el.avatar, d);
    el.roleBadge.textContent = ROLE_TEXT[d.role] || d.role || '—';
    if (d.accountStatus === 'BANNED') {
      el.roleBadge.className = 'badge gray';
      el.roleBadge.textContent = '已封禁';
    } else {
      el.roleBadge.className = 'badge purple';
    }
  }

  async function load() {
    const res = await api.me();
    if (res.code !== 0 || !res.data) {
      toast(res.message || '加载失败');
      setTimeout(() => location.replace('login.html?next=' + encodeURIComponent('me.html')), 800);
      return;
    }
    paintProfile(res.data);
  }

  /* ---------- 编辑资料（昵称 + 头像） ---------- */
  el.editProfile.addEventListener('click', () => {
    if (!me) { toast('资料尚未加载'); return; }

    let avatarUrl = me.avatarUrl || '';
    let saving = false;

    openModal(`
      <h3>编辑资料</h3>
      <div style="display:flex;justify-content:center;margin:2px 0 0">
        <button type="button" class="p-avatar" id="pAvatar" aria-label="更换头像"></button>
      </div>
      <div class="p-tip">点击头像更换图片（jpg/png，≤5MB），未上传时使用默认头像</div>
      <div style="text-align:center;margin-bottom:16px">
        <button type="button" class="btn-s" id="pReset">使用默认头像</button>
      </div>
      <div class="p-label">昵称</div>
      <input id="pNick" class="input-area" style="width:100%;margin-top:8px" maxlength="20"
             placeholder="请输入昵称" value="${esc(me.nickname || '')}">
      <div class="field-error" id="pErr">昵称不能为空</div>
      <div class="modal-foot" style="margin-top:18px">
        <button class="btn btn-ghost" id="mCancel">取消</button>
        <button class="btn" id="mSave">保存</button>
      </div>
      <input type="file" id="pFile" accept="image/*" hidden>`);

    const pAvatar = $('pAvatar'), pFile = $('pFile'), pNick = $('pNick');
    const pErr = $('pErr'), mSave = $('mSave');

    function paintPreview() {
      if (avatarUrl) pAvatar.innerHTML = '<img src="' + esc(avatarUrl) + '" alt="头像">';
      else pAvatar.textContent = (pNick.value.trim() || '?').slice(0, 1);
    }
    paintPreview();

    pNick.addEventListener('input', () => {
      pErr.classList.remove('show');
      pNick.classList.remove('error');
      if (!avatarUrl) paintPreview();
    });

    pAvatar.addEventListener('click', () => pFile.click());
    $('pReset').addEventListener('click', () => { avatarUrl = ''; paintPreview(); });

    pFile.addEventListener('change', async () => {
      const f = pFile.files && pFile.files[0];
      pFile.value = '';
      if (!f) return;
      if (!/^image\//.test(f.type)) { toast('请选择图片文件'); return; }
      if (f.size > 5 * 1024 * 1024) { toast('图片不能超过 5MB'); return; }

      const oldText = pAvatar.innerHTML;
      pAvatar.disabled = true;
      pAvatar.textContent = '上传中…';
      const r = await api.uploadImage(f, 'avatar');
      pAvatar.disabled = false;
      if (r.code !== 0 || !r.data || !r.data.url) {
        toast(r.message || '头像上传失败');
        pAvatar.innerHTML = oldText;
        return;
      }
      avatarUrl = r.data.url;
      paintPreview();
    });

    $('mCancel').addEventListener('click', closeModal);

    mSave.addEventListener('click', async () => {
      if (saving) return;
      const nickname = pNick.value.trim();
      if (!nickname) {
        pErr.classList.add('show');
        pNick.classList.add('error');
        return;
      }
      saving = true;
      mSave.disabled = true;
      mSave.textContent = '保存中…';

      const r = await api.updateProfile({ nickname, avatarUrl });

      saving = false;
      mSave.disabled = false;
      mSave.textContent = '保存';
      if (r.code !== 0) { toast(r.message || '保存失败'); return; }

      localStorage.setItem('nickname', nickname);
      paintProfile(Object.assign({}, me, { nickname, avatarUrl }));
      closeModal();
      toast('资料已更新');
    });
  });

  el.btnLogout.addEventListener('click', async () => {
    await api.logout();
    toast('已退出登录');
    setTimeout(() => location.replace('login.html'), 600);
  });

  load();
})();
