package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IUserService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 封禁申诉（M1）：用户端提交 */
@RestController
@RequestMapping("/appeals")
public class AppealController {

    private final IUserService userService;

    public AppealController(IUserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public Result submit(@RequestBody Map<String, String> body) {
        return userService.submitAppeal(body.get("reason"));
    }
}
