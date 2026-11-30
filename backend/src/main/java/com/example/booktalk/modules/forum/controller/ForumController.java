package com.example.booktalk.modules.forum.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.common.RateLimiter;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.forum.dto.PostDTO;
import com.example.booktalk.modules.forum.dto.ReplyDTO;
import com.example.booktalk.modules.forum.entity.ForumBoard;
import com.example.booktalk.modules.forum.service.ForumService;
import com.example.booktalk.modules.forum.vo.PostVO;
import com.example.booktalk.modules.forum.vo.ReplyVO;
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
@RequestMapping("/api")
public class ForumController {

    private final ForumService forumService;
    private final RateLimiter rateLimiter;

    public ForumController(ForumService forumService, RateLimiter rateLimiter) {
        this.forumService = forumService;
        this.rateLimiter = rateLimiter;
    }

    @GetMapping("/boards")
    public Result<List<ForumBoard>> boards() {
        return Result.ok(forumService.boards());
    }

    @GetMapping("/posts")
    public Result<PageResult<PostVO>> posts(PageQuery query,
                                            @RequestParam(required = false) Long boardId,
                                            @RequestParam(defaultValue = "latest") String sortBy) {
        return Result.ok(forumService.page(query, boardId, sortBy));
    }

    @GetMapping("/posts/my")
    @SaCheckLogin
    public Result<PageResult<PostVO>> myPosts(PageQuery query) {
        return Result.ok(forumService.myPosts(query));
    }

    @GetMapping("/posts/{id}")
    public Result<PostVO> detail(@PathVariable Long id) {
        return Result.ok(forumService.detail(id));
    }

    @PostMapping("/posts")
    @SaCheckLogin
    public Result<Long> create(@Valid @RequestBody PostDTO dto) {
        rateLimiter.check("post:" + SecurityUtils.userId(), 10, 60, "发帖过于频繁，请稍后再试");
        return Result.ok(forumService.createPost(dto));
    }

    @PutMapping("/posts/{id}")
    @SaCheckLogin
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody PostDTO dto) {
        forumService.updatePost(id, dto);
        return Result.ok();
    }

    @DeleteMapping("/posts/{id}")
    @SaCheckLogin
    public Result<Void> delete(@PathVariable Long id) {
        forumService.deletePost(id);
        return Result.ok();
    }

    @PostMapping("/posts/{id}/like")
    @SaCheckLogin
    public Result<Map<String, Object>> like(@PathVariable Long id) {
        return Result.ok(forumService.likePost(id));
    }

    @PostMapping("/posts/{id}/replies")
    @SaCheckLogin
    public Result<ReplyVO> reply(@PathVariable Long id, @Valid @RequestBody ReplyDTO dto) {
        rateLimiter.check("postReply:" + SecurityUtils.userId(), 20, 60, "回复过于频繁，请稍后再试");
        return Result.ok(forumService.reply(id, dto));
    }

    @DeleteMapping("/replies/{id}")
    @SaCheckLogin
    public Result<Void> deleteReply(@PathVariable Long id) {
        forumService.deleteReply(id);
        return Result.ok();
    }
}
