package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.LoginForm;
import com.se.project.resaleplatform.dto.ProfileForm;
import com.se.project.resaleplatform.dto.RegisterForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.entity.User;

/**
 * 账号与权限（M1）：登录注册、个人资料、管理员侧的封禁/申诉/邀请码。
 */
public interface IUserService extends IService<User> {

    // ---------- 登录注册 ----------
    Result sendCode(String phone);

    Result register(RegisterForm form);

    Result login(LoginForm form);

    Result logout();

    Result getProfile();

    Result updateProfile(ProfileForm form);

    // ---------- 管理员：用户 ----------
    Result listUsers(String keyword, String role);

    Result banUser(Long id, String reason);

    Result unbanUser(Long id);

    // ---------- 用户：封禁申诉 ----------
    Result submitAppeal(String reason);

    // ---------- 管理员：申诉 ----------
    Result listAppeals(String status);

    Result auditAppeal(Long id, Boolean agree, String remark);

    // ---------- 管理员：邀请码 ----------
    Result createInvite(String role, Integer expireHours);

    Result listInvites();

}
