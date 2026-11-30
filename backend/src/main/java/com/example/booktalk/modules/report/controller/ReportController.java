package com.example.booktalk.modules.report.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.example.booktalk.common.RateLimiter;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.report.dto.ReportDTO;
import com.example.booktalk.modules.report.service.ReportService;
import com.example.booktalk.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@SaCheckLogin
public class ReportController {

    private final ReportService reportService;
    private final RateLimiter rateLimiter;

    public ReportController(ReportService reportService, RateLimiter rateLimiter) {
        this.reportService = reportService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody ReportDTO dto) {
        rateLimiter.check("report:" + SecurityUtils.userId(), 10, 60, "举报过于频繁，请稍后再试");
        return Result.ok(reportService.create(dto));
    }
}
