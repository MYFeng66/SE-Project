package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.form.LoginForm;
import com.se.project.resaleplatform.dto.form.ProfileForm;
import com.se.project.resaleplatform.dto.form.RegisterForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.User;

/**
 * 账号与权限（M1）：登录注册、个人资料、管理员侧的封禁/申诉/邀请码。
 */
public interface IUserService extends IService<User> {

    // ---------- 登录注册 ----------
    /** 发送验证码（演示环境直接返回，60 秒限一次） */
    Result sendCode(String phone);

    /** 注册，邀请码选填，可注册客服/管理员 */
    Result register(RegisterForm form);

    /** 登录：密码或验证码二选一 */
    Result login(LoginForm form);

    /** 退出登录 */
    Result logout();

    /** 当前登录人资料 */
    Result getProfile();

    /** 修改个人资料（昵称、头像） */
    Result updateProfile(ProfileForm form);

    // ---------- 管理员：用户 ----------
    /** 用户检索：关键字 + 角色筛选 */
    Result listUsers(String keyword, String role);

    /** 封禁用户，必须填写原因 */
    Result banUser(Long id, String reason);

    /** 解封用户 */
    Result unbanUser(Long id);

    // ---------- 用户：封禁申诉 ----------
    /** 提交封禁申诉（理由不少于 10 字） */
    Result submitAppeal(String reason);

    // ---------- 管理员：申诉 ----------
    /** 申诉列表，可按状态筛选 */
    Result listAppeals(String status);

    /** 审核申诉，通过即自动解封 */
    Result auditAppeal(Long id, Boolean agree, String remark);

    // ---------- 管理员：邀请码 ----------
    /** 生成客服/管理员邀请码 */
    Result createInvite(String role, Integer expireHours);

    /** 邀请码列表 */
    Result listInvites();

    Result getSellerProfile(Long id);
}
