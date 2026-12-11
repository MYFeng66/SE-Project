package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.dto.form.LoginForm;
import com.se.project.resaleplatform.dto.form.ProfileForm;
import com.se.project.resaleplatform.dto.form.RegisterForm;
import com.se.project.resaleplatform.service.IUserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 账号与权限。
 *
 * <p>nginx 已剥掉 /api 前缀，所以这里的路径就是契约里 /api/auth/* 去掉 /api。
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final IUserService userService;

    public AuthController(IUserService userService) {
        this.userService = userService;
    }

    /** 获取验证码（演示环境直接返回，不真的发短信） */
    @PostMapping("/code")
    public Result sendCode(@RequestParam String phone) {
        return Result.success(userService.sendCode(phone));
    }

    /** 注册，inviteCode 选填 */
    @PostMapping("/register")
    public Result register(@RequestBody RegisterForm registerForm) {
        return Result.success(userService.register(registerForm));
    }

    /** 登录：传 password 走密码登录，不传则走验证码登录 */
    @PostMapping("/login")
    public Result login(@RequestBody LoginForm loginForm) {
        return Result.success(userService.login(loginForm));
    }

    /** 退出登录 */
    @PostMapping("/logout")
    public Result logout() {
        userService.logout();
        return Result.success();
    }

    /** 当前登录人信息 */
    @GetMapping("/me")
    public Result getProfile() {
        return Result.success(userService.getProfile());
    }

    /** 修改个人信息 */
    @PostMapping("/profile")
    public Result updateProfile(@RequestBody ProfileForm form) {
        userService.updateProfile(form);
        return Result.success();
    }
}
