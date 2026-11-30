package com.example.booktalk.modules.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.recommend.service.RecommendService;
import com.example.booktalk.modules.recommend.vo.RecommendVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/recommends")
@SaCheckRole("admin")
public class AdminRecommendController {

    private final RecommendService recommendService;

    public AdminRecommendController(RecommendService recommendService) {
        this.recommendService = recommendService;
    }

    @GetMapping
    public Result<PageResult<RecommendVO>> list(PageQuery query,
                                                @RequestParam(required = false) Integer status) {
        return Result.ok(recommendService.adminPage(query, status));
    }

    @PostMapping("/{id}/approve")
    public Result<Map<String, Object>> approve(@PathVariable Long id) {
        Long bookId = recommendService.approve(id);
        return Result.ok(Map.of("bookId", bookId));
    }

    @PostMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @RequestBody Map<String, String> body) {
        recommendService.reject(id, body.get("reason"));
        return Result.ok();
    }
}