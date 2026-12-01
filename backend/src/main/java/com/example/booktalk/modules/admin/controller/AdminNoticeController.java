package com.example.booktalk.modules.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.admin.service.AdminLogService;
import com.example.booktalk.modules.notice.dto.NoticeDTO;
import com.example.booktalk.modules.notice.entity.Notice;
import com.example.booktalk.modules.notice.service.NoticeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/notices")
@SaCheckRole("admin")
public class AdminNoticeController {

    private final NoticeService noticeService;
    private final AdminLogService adminLogService;

    public AdminNoticeController(NoticeService noticeService, AdminLogService adminLogService) {
        this.noticeService = noticeService;
        this.adminLogService = adminLogService;
    }

    @GetMapping
    public Result<PageResult<Notice>> list(PageQuery query, @RequestParam(required = false) Integer type) {
        return Result.ok(noticeService.adminPage(query, type));
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody NoticeDTO dto) {
        Long id = noticeService.create(dto);
        adminLogService.log("notice", "新增公告/轮播", "notice", id, dto.getTitle());
        return Result.ok(id);
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody NoticeDTO dto) {
        noticeService.update(id, dto);
        adminLogService.log("notice", "修改公告/轮播", "notice", id, dto.getTitle());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        noticeService.delete(id);
        adminLogService.log("notice", "删除公告/轮播", "notice", id, null);
        return Result.ok();
    }
}