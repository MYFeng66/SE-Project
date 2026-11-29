package com.se.project.resaleplatform.controller.admin;

import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IUserService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 管理端：用户、申诉、邀请码（都是账号这条线） */
@RestController
@RequestMapping("/admin")
public class AdminUserController {

    private final IUserService userService;

    public AdminUserController(IUserService userService) {
        this.userService = userService;
    }

    /** 用户检索 */
    @GetMapping("/users")
    public Result listUsers(@RequestParam(required = false) String keyword,
                            @RequestParam(required = false) String role) {
        return userService.listUsers(keyword, role);
    }

    /** 封禁 */
    @PostMapping("/users/{id}/ban")
    public Result ban(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return userService.banUser(id, body.get("reason"));
    }

    /** 解封 */
    @PostMapping("/users/{id}/unban")
    public Result unban(@PathVariable Long id) {
        return userService.unbanUser(id);
    }

    /** 申诉列表 */
    @GetMapping("/appeals")
    public Result listAppeals(@RequestParam(required = false) String status) {
        return userService.listAppeals(status);
    }

    /** 审核申诉，通过即自动解封 */
    @PostMapping("/appeals/{id}/audit")
    public Result audit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Boolean agree = Boolean.TRUE.equals(body.get("agree"));
        Object remark = body.get("remark");
        return userService.auditAppeal(id, agree, remark == null ? null : remark.toString());
    }

    /** 生成邀请码 */
    @PostMapping("/invites")
    public Result createInvite(@RequestBody Map<String, Object> body) {
        Object hours = body.get("expireHours");
        return userService.createInvite((String) body.get("role"),
                hours == null ? null : Integer.valueOf(hours.toString()));
    }

    /** 邀请码列表 */
    @GetMapping("/invites")
    public Result listInvites() {
        return userService.listInvites();
    }
}
