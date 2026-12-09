package com.se.project.resaleplatform.dto.form;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 注册入参：inviteCode 选填，填了才开通客服 / 管理员角色。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class RegisterForm {
    private String phone;
    private String password;
    private String code;
    private String inviteCode;
}
