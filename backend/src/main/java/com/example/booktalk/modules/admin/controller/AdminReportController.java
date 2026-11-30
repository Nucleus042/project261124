package com.example.booktalk.modules.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.report.dto.ReportHandleDTO;
import com.example.booktalk.modules.report.service.ReportService;
import com.example.booktalk.modules.report.vo.ReportVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/reports")
@SaCheckRole("admin")
public class AdminReportController {

    private final ReportService reportService;

    public AdminReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    public Result<PageResult<ReportVO>> list(PageQuery query,
                                             @RequestParam(required = false) Integer status,
                                             @RequestParam(required = false) String targetType) {
        return Result.ok(reportService.adminPage(query, status, targetType));
    }

    @PostMapping("/{id}/handle")
    public Result<Void> handle(@PathVariable Long id, @Valid @RequestBody ReportHandleDTO dto) {
        reportService.handle(id, dto);
        return Result.ok();
    }
}