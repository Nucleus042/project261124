package com.example.booktalk.modules.social.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.forum.service.ForumService;
import com.example.booktalk.modules.forum.vo.PostVO;
import com.example.booktalk.modules.review.service.ReviewService;
import com.example.booktalk.modules.review.vo.ReviewVO;
import com.example.booktalk.modules.social.service.FollowService;
import com.example.booktalk.modules.social.vo.FeedItemVO;
import com.example.booktalk.modules.social.vo.FollowUserVO;
import com.example.booktalk.modules.social.vo.PublicUserVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class UserPublicController {

    private final FollowService followService;
    private final ReviewService reviewService;
    private final ForumService forumService;

    public UserPublicController(FollowService followService, ReviewService reviewService,
                                ForumService forumService) {
        this.followService = followService;
        this.reviewService = reviewService;
        this.forumService = forumService;
    }

    @GetMapping("/users/{id}")
    public Result<PublicUserVO> profile(@PathVariable Long id) {
        return Result.ok(followService.publicProfile(id));
    }

    @PostMapping("/users/{id}/follow")
    @SaCheckLogin
    public Result<Map<String, Object>> toggleFollow(@PathVariable Long id) {
        return Result.ok(followService.toggleFollow(id));
    }

    @GetMapping("/users/{id}/following")
    public Result<PageResult<FollowUserVO>> following(@PathVariable Long id, PageQuery query) {
        return Result.ok(followService.following(id, query));
    }

    @GetMapping("/users/{id}/followers")
    public Result<PageResult<FollowUserVO>> followers(@PathVariable Long id, PageQuery query) {
        return Result.ok(followService.followers(id, query));
    }

    @GetMapping("/users/{id}/reviews")
    public Result<PageResult<ReviewVO>> userReviews(@PathVariable Long id, PageQuery query) {
        return Result.ok(reviewService.userPublicPage(id, query));
    }

    @GetMapping("/users/{id}/posts")
    public Result<PageResult<PostVO>> userPosts(@PathVariable Long id, PageQuery query) {
        return Result.ok(forumService.userPublicPage(id, query));
    }

    @GetMapping("/feed")
    @SaCheckLogin
    public Result<PageResult<FeedItemVO>> feed(PageQuery query,
                                               @RequestParam(defaultValue = "all") String type) {
        return Result.ok(followService.feed(query, type));
    }
}
