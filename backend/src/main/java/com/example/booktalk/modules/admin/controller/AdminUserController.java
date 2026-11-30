package com.example.booktalk.modules.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.admin.dto.UserRoleDTO;
import com.example.booktalk.modules.admin.service.AdminLogService;
import com.example.booktalk.modules.user.service.UserService;
import com.example.booktalk.modules.user.vo.UserVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@SaCheckRole("admin")
public class AdminUserController {

    private final UserService userService;
    private final AdminLogService adminLogService;

    public AdminUserController(UserService userService, AdminLogService adminLogService) {
        this.userService = userService;
        this.adminLogService = adminLogService;
    }

    @GetMapping
    public Result<PageResult<UserVO>> list(PageQuery query) {
        return Result.ok(userService.adminPage(query));
    }

    @PutMapping("/{id}/status")
    public Result<Void> status(@PathVariable Long id, @RequestParam Integer status) {
        userService.updateStatus(id, status);
        adminLogService.log("user", status == 1 ? "启用账号" : "禁用账号", "user", id, null);
        return Result.ok();
    }

    @PutMapping("/{id}/role")
    public Result<Void> role(@PathVariable Long id, @Valid @RequestBody UserRoleDTO dto) {
        userService.updateRole(id, dto.getRole());
        adminLogService.log("user", "调整角色为 " + dto.getRole(), "user", id, null);
        return Result.ok();
    }
}