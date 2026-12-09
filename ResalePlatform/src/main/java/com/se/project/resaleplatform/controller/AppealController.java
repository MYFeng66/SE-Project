package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.form.ReasonForm;
import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IUserService;
import org.springframework.web.bind.annotation.*;

/** 封禁申诉（M1）：用户端提交 */
@RestController
@RequestMapping("/appeals")
public class AppealController {

    private final IUserService userService;

    public AppealController(IUserService userService) {
        this.userService = userService;
    }

    /** 提交封禁申诉，body 需含 reason（不少于 10 字） */
    @PostMapping
    public Result submit(@RequestBody ReasonForm form) {
        return userService.submitAppeal(form.getReason());
    }
}
