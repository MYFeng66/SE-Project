package com.se.project.resaleplatform.dto.form;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录入参：password 与 code 二选一，有 password 走密码登录，否则走验证码登录。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoginForm {
    private String phone;
    private String password;
    private String code;
}
