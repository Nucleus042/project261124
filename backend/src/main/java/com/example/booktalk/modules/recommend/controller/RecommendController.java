package com.example.booktalk.modules.recommend.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.common.RateLimiter;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.recommend.dto.RecommendDTO;
import com.example.booktalk.modules.recommend.service.RecommendService;
import com.example.booktalk.modules.recommend.vo.RecommendVO;
import com.example.booktalk.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/recommends")
@SaCheckLogin
public class RecommendController {

    private final RecommendService recommendService;
    private final RateLimiter rateLimiter;

    public RecommendController(RecommendService recommendService, RateLimiter rateLimiter) {
        this.recommendService = recommendService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping
    public Result<Long> submit(@Valid @RequestBody RecommendDTO dto) {
        rateLimiter.check("recommend:" + SecurityUtils.userId(), 10, 60, "提交推荐过于频繁，请稍后再试");
        return Result.ok(recommendService.submit(dto));
    }

    @GetMapping("/check")
    public Result<Map<String, Object>> check(@RequestParam String title, @RequestParam String author) {
        return Result.ok(recommendService.check(title, author));
    }

    @GetMapping("/me")
    public Result<PageResult<RecommendVO>> my(PageQuery query) {
        return Result.ok(recommendService.myPage(query));
    }
}
