package com.example.booktalk.modules.user.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.example.booktalk.common.RateLimiter;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.user.dto.LoginDTO;
import com.example.booktalk.modules.user.dto.RegisterDTO;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.service.UserService;
import com.example.booktalk.modules.user.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final RateLimiter rateLimiter;

    public AuthController(UserService userService, RateLimiter rateLimiter) {
        this.userService = userService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/register")
    public Result<UserVO> register(@Valid @RequestBody RegisterDTO dto, HttpServletRequest request) {
        rateLimiter.check("register:" + clientIp(request), 10, 60, "注册请求过于频繁，请稍后再试");
        return Result.ok(userService.register(dto));
    }

    @PostMapping("/login")
    public Result<String> login(@Valid @RequestBody LoginDTO dto, HttpServletRequest request) {
        String key = "login:" + clientIp(request) + ":" + dto.getUsername().trim();
        rateLimiter.check(key, 10, 60, "登录尝试过于频繁，请 1 分钟后再试");
        User user = userService.login(dto);
        StpUtil.login(user.getId());
        return Result.ok(StpUtil.getTokenValue());
    }

    @PostMapping("/logout")
    @SaCheckLogin
    public Result<Void> logout() {
        StpUtil.logout();
        return Result.ok();
    }

    @GetMapping("/me")
    @SaCheckLogin
    public Result<UserVO> me() {
        return Result.ok(userService.me());
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
