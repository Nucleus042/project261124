package com.example.booktalk.modules.admin.controller;

import com.example.booktalk.common.Result;
import com.example.booktalk.modules.admin.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/stats")
public class PublicStatsController {

    private final StatsService statsService;

    public PublicStatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/summary")
    public Result<Map<String, Object>> summary() {
        return Result.ok(statsService.summary());
    }
}