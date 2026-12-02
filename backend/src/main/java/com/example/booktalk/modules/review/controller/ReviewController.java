package com.example.booktalk.modules.review.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.common.RateLimiter;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.review.dto.ReviewDTO;
import com.example.booktalk.modules.review.dto.ReviewReplyDTO;
import com.example.booktalk.modules.review.service.ReviewService;
import com.example.booktalk.modules.review.vo.ReviewReplyVO;
import com.example.booktalk.modules.review.vo.ReviewVO;
import com.example.booktalk.security.SecurityUtils;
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

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;
    private final RateLimiter rateLimiter;

    public ReviewController(ReviewService reviewService, RateLimiter rateLimiter) {
        this.reviewService = reviewService;
        this.rateLimiter = rateLimiter;
    }

    @GetMapping
    public Result<PageResult<ReviewVO>> page(@RequestParam Long bookId,
                                             @RequestParam(defaultValue = "time") String sortBy,
                                             @RequestParam(defaultValue = "1") long current,
                                             @RequestParam(defaultValue = "10") long size) {
        return Result.ok(reviewService.page(bookId, sortBy, current, size));
    }

    @GetMapping("/my")
    @SaCheckLogin
    public Result<PageResult<ReviewVO>> my(PageQuery query) {
        return Result.ok(reviewService.myPage(query));
    }

    @GetMapping("/my/book/{bookId}")
    @SaCheckLogin
    public Result<ReviewVO> myByBook(@PathVariable Long bookId) {
        return Result.ok(reviewService.myByBook(bookId));
    }

    @PostMapping
    @SaCheckLogin
    public Result<Map<String, Object>> save(@Valid @RequestBody ReviewDTO dto) {
        rateLimiter.check("review:" + SecurityUtils.userId(), 15, 60, "操作过于频繁，请稍后再发表书评");
        Long id = reviewService.save(dto);
        return Result.ok(Map.of("reviewId", id));
    }

    @PutMapping("/{id}")
    @SaCheckLogin
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody ReviewDTO dto) {
        reviewService.update(id, dto);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @SaCheckLogin
    public Result<Void> delete(@PathVariable Long id) {
        reviewService.delete(id);
        return Result.ok();
    }

    @PostMapping("/{id}/like")
    @SaCheckLogin
    public Result<Map<String, Object>> like(@PathVariable Long id) {
        return Result.ok(reviewService.like(id));
    }

    @PostMapping("/{id}/replies")
    @SaCheckLogin
    public Result<ReviewReplyVO> reply(@PathVariable Long id, @Valid @RequestBody ReviewReplyDTO dto) {
        rateLimiter.check("reviewReply:" + SecurityUtils.userId(), 20, 60, "回复过于频繁，请稍后再试");
        return Result.ok(reviewService.reply(id, dto));
    }

    @GetMapping("/{id}/replies")
    public Result<List<ReviewReplyVO>> replies(@PathVariable Long id) {
        return Result.ok(reviewService.listReplies(id));
    }

    @DeleteMapping("/replies/{replyId}")
    @SaCheckLogin
    public Result<Void> deleteReply(@PathVariable Long replyId) {
        reviewService.deleteReply(replyId);
        return Result.ok();
    }
}
