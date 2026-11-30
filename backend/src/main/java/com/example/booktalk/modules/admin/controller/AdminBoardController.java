package com.example.booktalk.modules.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.admin.service.AdminLogService;
import com.example.booktalk.modules.forum.entity.ForumBoard;
import com.example.booktalk.modules.forum.service.ForumService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/boards")
@SaCheckRole("admin")
public class AdminBoardController {

    private final ForumService forumService;
    private final AdminLogService adminLogService;

    public AdminBoardController(ForumService forumService, AdminLogService adminLogService) {
        this.forumService = forumService;
        this.adminLogService = adminLogService;
    }

    @PostMapping
    public Result<Long> create(@RequestBody ForumBoard board) {
        Long id = forumService.createBoard(board);
        adminLogService.log("board", "新增板块", "board", id, board.getName());
        return Result.ok(id);
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody ForumBoard board) {
        forumService.updateBoard(id, board);
        adminLogService.log("board", "修改板块", "board", id, board.getName());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        forumService.deleteBoard(id);
        adminLogService.log("board", "删除板块", "board", id, null);
        return Result.ok();
    }
}