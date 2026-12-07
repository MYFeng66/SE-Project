package com.se.project.resaleplatform.controller;


import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.service.IUserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class UserController {

    private final IUserService userService;

    public UserController(IUserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{id}")
    public Result getSellerProfile(@PathVariable Long id){
        return userService.getSellerProfile(id);
    }
}
