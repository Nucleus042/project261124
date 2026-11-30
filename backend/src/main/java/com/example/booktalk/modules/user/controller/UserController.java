package com.example.booktalk.modules.user.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.user.dto.ChangePasswordDTO;
import com.example.booktalk.modules.user.dto.ProfileDTO;
import com.example.booktalk.modules.user.service.UserService;
import com.example.booktalk.modules.user.vo.UserVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
@SaCheckLogin
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/profile")
    public Result<UserVO> profile() {
        return Result.ok(userService.me());
    }

    @PutMapping("/profile")
    public Result<Void> updateProfile(@Valid @RequestBody ProfileDTO dto) {
        userService.updateProfile(dto);
        return Result.ok();
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordDTO dto) {
        userService.changePassword(dto);
        return Result.ok();
    }
}