/* ==========================================================
   login.js —— 界面1 登录 / 注册 交互
   覆盖需求：REQ-001 注册、REQ-002 双方式登录、REQ-003 验证码直返、
             REQ-028 封号拦截、REQ-040 邀请码
   ========================================================== */
(function () {
  'use strict';

  const $ = (id) => document.getElementById(id);
  const el = {
    segmented: $('segmented'),
    phone: $('phone'), pwdField: $('pwdField'), password: $('password'),
    codeField: $('codeField'), code: $('code'), btnCode: $('btnCode'),
    codeBox: $('codeBox'), codeValue: $('codeValue'),
    inviteToggle: $('inviteToggle'), inviteField: $('inviteField'), invite: $('invite'),
    btnLogin: $('btnLogin'), toast: $('toast'),
    hintPhone: $('phoneHint'), hintPwd: $('pwdHint'), hintCode: $('codeHint'),
    mask: $('mask'), modalTitle: $('modalTitle'), modalText: $('modalText'),
    modalOk: $('modalOk'), modalCancel: $('modalCancel'),
  };

  let mode = 'password';   // password | code
  let countdown = 0;

  /* ---------- 工具 ---------- */
  function toast(msg, ms = 2000) {
    el.toast.textContent = msg;
    el.toast.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => el.toast.classList.remove('show'), ms);
  }
  function showHint(node, show) { node.classList.toggle('show', !!show); }
  function openModal(title, text, onOk) {
    el.modalTitle.textContent = title;
    el.modalText.textContent = text;
    el.mask.classList.add('show');
    el.modalOk.onclick = () => { el.mask.classList.remove('show'); onOk && onOk(); };
    el.modalCancel.onclick = () => el.mask.classList.remove('show');
  }

  /* ---------- 登录方式切换 ---------- */
  el.segmented.addEventListener('click', (e) => {
    const btn = e.target.closest('button[data-mode]');
    if (!btn) return;
    mode = btn.dataset.mode;
    [...el.segmented.children].forEach((b) => b.classList.toggle('active', b === btn));
    el.pwdField.style.display = mode === 'password' ? '' : 'none';
    el.codeField.style.display = mode === 'code' ? '' : 'none';
    showHint(el.hintPwd, false);
    showHint(el.hintCode, false);
  });

  /* ---------- 获取验证码：走 mock，直返并展示 ---------- */
  el.btnCode.addEventListener('click', async () => {
    const phone = el.phone.value.trim();
    if (!/^1\d{10}$/.test(phone)) {
      showHint(el.hintPhone, true);
      el.phone.focus();
      return;
    }
    showHint(el.hintPhone, false);

    const res = await api.sendCode(phone);
    if (res.code !== 0) { toast(res.message); return; }

    // 直返展示（REQ-003）
    el.codeValue.textContent = res.data.code;
    el.codeBox.classList.add('show');
    toast('验证码已生成，见下方提示');

    // 60 秒倒计时
    countdown = 60;
    el.btnCode.disabled = true;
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

  /* ---------- 登录 ---------- */
  el.btnLogin.addEventListener('click', async () => {
    const phone = el.phone.value.trim();
    if (!/^1\d{10}$/.test(phone)) { showHint(el.hintPhone, true); el.phone.focus(); return; }
    showHint(el.hintPhone, false);

    let payload = { phone };
    if (mode === 'password') {
      const pwd = el.password.value;
      if (pwd.length < 6) { showHint(el.hintPwd, true); el.password.focus(); return; }
      showHint(el.hintPwd, false);
      payload.password = pwd;
    } else {
      const code = el.code.value.trim();
      if (!/^\d{6}$/.test(code)) { showHint(el.hintCode, true); el.code.focus(); return; }
      showHint(el.hintCode, false);
      payload.code = code;
    }

    el.btnLogin.disabled = true;
    el.btnLogin.textContent = '登录中…';

    const res = await api.login(payload);

    el.btnLogin.disabled = false;
    el.btnLogin.textContent = '登 录';

    if (res.code !== 0) {
      // 封号：提示申诉，不进入任何界面（REQ-028）
      if (res.code === 40102) {
        openModal('账号已被封禁', res.message + '，是否前往提交申诉？', () => toast('（演示）跳转申诉页'));
        return;
      }
      toast(res.message);
      return;
    }

    const { role, nickname, redirect } = res.data;
    const roleText = { USER: '普通用户', CUSTOMER_SERVICE: '客服', ADMIN: '管理员' }[role];
    const next = new URLSearchParams(location.search).get('next');
    const target = next || redirect;
    openModal('登录成功', `${nickname}，当前角色：${roleText}，即将进入「${target}」。`, () => {
      // 目标页尚未创建时给出提示，避免 404
      fetch(target, { method: 'HEAD' })
        .then((r) => { if (r.ok) location.href = target; else toast('该界面待建：' + target); })
        .catch(() => toast('该界面待建：' + target));
    });
  });

  /* ---------- 演示账号快捷填充 ---------- */
  document.querySelectorAll('.demo-bar a[data-fill]').forEach((a) => {
    a.addEventListener('click', () => {
      el.phone.value = a.dataset.fill;
      if (mode === 'password') el.password.value = '123456';
      toast('已填入：' + a.dataset.fill);
    });
  });

  /* ---------- 注册入口：跳到独立注册页 ---------- */
  $('toRegister').addEventListener('click', (e) => {
    e.preventDefault();
    const phone = el.phone.value.trim();
    location.href = 'register.html' + (phone ? '?phone=' + encodeURIComponent(phone) : '');
  });

  /* ---------- 输入即清错误 ---------- */
  el.phone.addEventListener('input', () => showHint(el.hintPhone, false));

  /* ---------- 截图用：#clean 隐藏演示区；#code 直接进验证码模式 ---------- */
  if (location.hash.indexOf('clean') >= 0) document.body.classList.add('clean');
  if (location.hash.indexOf('code') >= 0) {
    document.querySelector('#segmented button[data-mode="code"]').click();
    el.phone.value = '13800008888';
    setTimeout(() => el.btnCode.click(), 200);
  }
  /* ---------- 从注册页跳回：预填手机号 + 提示 ---------- */
  (function () {
    const q = new URLSearchParams(location.search);
    const phone = q.get('phone');
    if (phone) {
      el.phone.value = phone;
      el.password.focus();
    }
    if (q.get('registered') === '1') {
      toast('注册成功，请使用新账号登录');
    }
  })();
})();