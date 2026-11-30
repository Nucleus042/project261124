package com.example.booktalk.modules.notice.controller;

import com.example.booktalk.common.Result;
import com.example.booktalk.modules.notice.entity.Notice;
import com.example.booktalk.modules.notice.service.NoticeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notices")
public class NoticeController {

    private final NoticeService noticeService;

    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    @GetMapping
    public Result<List<Notice>> list(@RequestParam(required = false) Integer type) {
        return Result.ok(noticeService.publicList(type));
    }
}