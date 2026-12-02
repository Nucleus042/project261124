package com.example.booktalk.modules.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.admin.service.AdminLogService;
import com.example.booktalk.modules.admin.service.StatsService;
import com.example.booktalk.modules.admin.vo.OperationLogVO;
import com.example.booktalk.modules.admin.vo.StatsVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@SaCheckRole("admin")
public class AdminStatsController {

    private final StatsService statsService;
    private final AdminLogService adminLogService;

    public AdminStatsController(StatsService statsService, AdminLogService adminLogService) {
        this.statsService = statsService;
        this.adminLogService = adminLogService;
    }

    @GetMapping("/stats")
    public Result<StatsVO> stats(@RequestParam(defaultValue = "7d") String range) {
        return Result.ok(statsService.stats(range));
    }

    @GetMapping("/logs")
    public Result<PageResult<OperationLogVO>> logs(PageQuery query,
                                                   @RequestParam(required = false) String module,
                                                   @RequestParam(required = false) Long adminId,
                                                   @RequestParam(required = false) String adminAccount) {
        return Result.ok(adminLogService.page(query, module, adminId, adminAccount));
    }

    @GetMapping("/logs/admins")
    public Result<List<Map<String, Object>>> logAdmins() {
        return Result.ok(adminLogService.listOperators());
    }
}