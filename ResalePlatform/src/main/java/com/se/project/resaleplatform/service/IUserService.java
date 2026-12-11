package com.se.project.resaleplatform.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.se.project.resaleplatform.dto.form.LoginForm;
import com.se.project.resaleplatform.dto.form.ProfileForm;
import com.se.project.resaleplatform.dto.form.RegisterForm;
import com.se.project.resaleplatform.entity.User;

import java.util.List;
import java.util.Map;

/**
 * 账号与权限（M1）：登录注册、个人资料、管理员侧的封禁/申诉/邀请码。
 */
public interface IUserService extends IService<User> {

    // ---------- 登录注册 ----------
    /** 发送验证码（演示环境直接返回，60 秒限一次） */
    Map<String, Object> sendCode(String phone);

    /** 注册，邀请码选填，可注册客服/管理员 */
    Map<String, Object> register(RegisterForm form);

    /** 登录：密码或验证码二选一 */
    Map<String, Object> login(LoginForm form);

    /** 退出登录 */
    void logout();

    /** 当前登录人资料 */
    Map<String, Object> getProfile();

    /** 修改个人资料（昵称、头像） */
    void updateProfile(ProfileForm form);

    // ---------- 管理员：用户 ----------
    /** 用户检索：关键字 + 角色筛选 */
    List<Map<String, Object>> listUsers(String keyword, String role);

    /** 封禁用户，必须填写原因 */
    void banUser(Long id, String reason);

    /** 解封用户 */
    void unbanUser(Long id);

    // ---------- 用户：封禁申诉 ----------
    /** 提交封禁申诉（理由不少于 10 字） */
    Map<String, Object> submitAppeal(String reason);

    // ---------- 管理员：申诉 ----------
    /** 申诉列表，可按状态筛选 */
    List<Map<String, Object>> listAppeals(String status);

    /** 审核申诉，通过即自动解封 */
    void auditAppeal(Long id, Boolean agree, String remark);

    // ---------- 管理员：邀请码 ----------
    /** 生成客服/管理员邀请码 */
    Map<String, Object> createInvite(String role, Integer expireHours);

    /** 邀请码列表 */
    List<Map<String, Object>> listInvites();

    /** 卖家公开资料（仅昵称、头像等公开字段） */
    Map<String, Object> getSellerProfile(Long id);
}
