package com.example.booktalk.modules.point.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.point.entity.PointLog;
import com.example.booktalk.modules.point.service.PointService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/points")
public class PointController {

    private final PointService pointService;

    public PointController(PointService pointService) {
        this.pointService = pointService;
    }

    @GetMapping("/logs")
    @SaCheckLogin
    public Result<PageResult<PointLog>> logs(PageQuery query) {
        return Result.ok(pointService.myLogs(query));
    }

    @GetMapping("/rules")
    public Result<Map<String, Object>> rules() {
        return Result.ok(pointService.rules());
    }
}
