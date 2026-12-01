package com.example.booktalk.modules.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.admin.service.AdminLogService;
import com.example.booktalk.modules.booklist.service.BookListService;
import com.example.booktalk.modules.booklist.vo.BookListVO;
import com.example.booktalk.modules.forum.dto.PostUpdateDTO;
import com.example.booktalk.modules.forum.service.ForumService;
import com.example.booktalk.modules.forum.vo.PostVO;
import com.example.booktalk.modules.review.service.ReviewService;
import com.example.booktalk.modules.review.vo.ReviewVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@SaCheckRole("admin")
public class AdminContentController {

    private final ReviewService reviewService;
    private final ForumService forumService;
    private final BookListService bookListService;
    private final AdminLogService adminLogService;

    public AdminContentController(ReviewService reviewService, ForumService forumService,
                                  BookListService bookListService, AdminLogService adminLogService) {
        this.reviewService = reviewService;
        this.forumService = forumService;
        this.bookListService = bookListService;
        this.adminLogService = adminLogService;
    }

    // ------------------------------ 书评审核

    @GetMapping("/reviews")
    public Result<PageResult<ReviewVO>> reviews(PageQuery query,
                                                @RequestParam(required = false) Integer status,
                                                @RequestParam(required = false) Long bookId,
                                                @RequestParam(required = false) Integer featured) {
        return Result.ok(reviewService.adminPage(query, status, bookId, featured));
    }

    @PutMapping("/reviews/{id}/status")
    public Result<Void> reviewStatus(@PathVariable Long id, @RequestParam Integer status) {
        reviewService.setStatus(id, status);
        adminLogService.log("content", status == 1 ? "恢复书评" : "隐藏书评", "review", id, null);
        return Result.ok();
    }

    @PutMapping("/reviews/{id}/featured")
    public Result<Void> reviewFeatured(@PathVariable Long id, @RequestParam boolean featured) {
        reviewService.featured(id, featured);
        adminLogService.log("content", featured ? "加精书评" : "取消加精", "review", id, null);
        return Result.ok();
    }

    @DeleteMapping("/reviews/{id}")
    public Result<Void> deleteReview(@PathVariable Long id) {
        reviewService.delete(id);
        adminLogService.log("content", "删除书评", "review", id, null);
        return Result.ok();
    }

    // ------------------------------ 帖子审核

    @GetMapping("/posts")
    public Result<PageResult<PostVO>> posts(PageQuery query) {
        return Result.ok(forumService.adminPage(query));
    }

    @PutMapping("/posts/{id}")
    public Result<Void> updatePost(@PathVariable Long id, @Valid @RequestBody PostUpdateDTO dto) {
        forumService.adminUpdate(id, dto);
        adminLogService.log("content", "调整帖子状态", "post", id, String.valueOf(dto));
        return Result.ok();
    }

    @DeleteMapping("/posts/{id}")
    public Result<Void> deletePost(@PathVariable Long id) {
        forumService.deletePost(id);
        adminLogService.log("content", "删除帖子", "post", id, null);
        return Result.ok();
    }

    // ------------------------------ 书单审核

    @GetMapping("/booklists")
    public Result<PageResult<BookListVO>> booklists(PageQuery query) {
        return Result.ok(bookListService.adminPage(query));
    }

    @DeleteMapping("/booklists/{id}")
    public Result<Void> deleteBookList(@PathVariable Long id) {
        bookListService.delete(id);
        adminLogService.log("content", "删除书单", "book_list", id, null);
        return Result.ok();
    }
}