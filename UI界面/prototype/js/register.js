/* ==========================================================
   register.js —— 注册页
   流程：手机号 → 获取验证码（直返）→ 密码 → 可选邀请码 → 注册成功回登录页
   对应接口：POST /auth/code、POST /auth/register
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = {
    phone: $('phone'), code: $('code'), btnCode: $('btnCode'),
    codeBox: $('codeBox'), codeValue: $('codeValue'),
    password: $('password'), password2: $('password2'),
    inviteToggle: $('inviteToggle'), inviteField: $('inviteField'), invite: $('invite'),
    btnRegister: $('btnRegister'), toast: $('toast'),
    hintPhone: $('phoneHint'), hintCode: $('codeHint'),
    hintPwd: $('pwdHint'), hintPwd2: $('pwd2Hint'),
  };

  let countdown = 0;

  function toast(msg, ms = 2200) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), ms);
  }
  const showHint = (node, show) => node.classList.toggle('show', !!show);
  const phoneOk = () => /^1[3-9]\d{9}$/.test(el.phone.value.trim());

  /* ---------- 获取验证码 ---------- */
  el.btnCode.addEventListener('click', async () => {
    if (!phoneOk()) { showHint(el.hintPhone, true); el.phone.focus(); return; }
    showHint(el.hintPhone, false);

    el.btnCode.disabled = true;
    const res = await api.sendCode(el.phone.value.trim());

    if (res.code !== 0) {
      el.btnCode.disabled = false;
      toast(res.message);
      return;
    }

    // 验证码直返展示（REQ-003）
    el.codeValue.textContent = res.data.code;
    el.codeBox.classList.add('show');
    toast('验证码已生成，见下方提示');

    countdown = 60;
    el.btnCode.textContent = countdown + 's 后重发';
    const timer = setInterval(() => {
      countdown -= 1;
      if (countdown <= 0) {
        clearInterval(timer);
        el.btnCode.disabled = false;
        el.btnCode.textContent = '获取验证码';
      } else {
        el.btnCode.textContent = countdown + 's 后重发';
      }
    }, 1000);
  });

  /* ---------- 邀请码折叠 ---------- */
  el.inviteToggle.addEventListener('click', () => {
    const shown = el.inviteField.style.display !== 'none';
    el.inviteField.style.display = shown ? 'none' : '';
    el.inviteToggle.querySelector('span').textContent = shown ? '点击填写' : '收起';
  });

  document.querySelectorAll('.demo-bar a[data-fill]').forEach((a) => {
    a.addEventListener('click', () => {
      el.inviteField.style.display = '';
      el.inviteToggle.querySelector('span').textContent = '收起';
      el.invite.value = a.dataset.fill;
      toast('已填入邀请码：' + a.dataset.fill);
    });
  });

  /* ---------- 注册 ---------- */
  el.btnRegister.addEventListener('click', async () => {
    const phone = el.phone.value.trim();

    if (!phoneOk()) { showHint(el.hintPhone, true); el.phone.focus(); return; }
    showHint(el.hintPhone, false);

    const code = el.code.value.trim();
    if (!/^\d{6}$/.test(code)) { showHint(el.hintCode, true); el.code.focus(); return; }
    showHint(el.hintCode, false);

    const pwd = el.password.value;
    if (pwd.length < 6) { showHint(el.hintPwd, true); el.password.focus(); return; }
    showHint(el.hintPwd, false);

    if (pwd !== el.password2.value) { showHint(el.hintPwd2, true); el.password2.focus(); return; }
    showHint(el.hintPwd2, false);

    el.btnRegister.disabled = true;
    el.btnRegister.textContent = '注册中…';

    const res = await api.register({
      phone,
      password: pwd,
      code,
      inviteCode: el.invite.value.trim() || null,
    });

    el.btnRegister.disabled = false;
    el.btnRegister.textContent = '注 册';

    if (res.code !== 0) {
      toast(res.message);
      return;
    }

    const roleText = {
      USER: '普通用户', CUSTOMER_SERVICE: '客服', ADMIN: '管理员',
    }[res.data.role] || '普通用户';

    toast('注册成功，正在返回登录…');
    setTimeout(() => {
      location.href = 'login.html?phone=' + encodeURIComponent(phone) + '&registered=1';
    }, 900);
  });

  /* ---------- 输入即清错误 ---------- */
  el.phone.addEventListener('input', () => showHint(el.hintPhone, false));
  el.code.addEventListener('input', () => showHint(el.hintCode, false));
  el.password.addEventListener('input', () => showHint(el.hintPwd, false));
  el.password2.addEventListener('input', () => showHint(el.hintPwd2, false));

  /* ---------- 进入页面：手机号预填（从登录页跳来时） ---------- */
  const q = new URLSearchParams(location.search);
  if (q.get('phone')) el.phone.value = q.get('phone');
  el.phone.focus();
})();
