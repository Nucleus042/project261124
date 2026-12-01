package com.example.booktalk.modules.booklist.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.common.RateLimiter;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.booklist.dto.BookListDTO;
import com.example.booktalk.modules.booklist.dto.BookListItemDTO;
import com.example.booktalk.modules.booklist.service.BookListService;
import com.example.booktalk.modules.booklist.vo.BookListVO;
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

import java.util.Map;

@RestController
@RequestMapping("/api/booklists")
public class BookListController {

    private final BookListService bookListService;
    private final RateLimiter rateLimiter;

    public BookListController(BookListService bookListService, RateLimiter rateLimiter) {
        this.bookListService = bookListService;
        this.rateLimiter = rateLimiter;
    }

    @GetMapping
    public Result<PageResult<BookListVO>> page(PageQuery query,
                                               @RequestParam(required = false) Long userId,
                                               @RequestParam(required = false) Long bookId) {
        return Result.ok(bookListService.page(query, userId, bookId));
    }

    @GetMapping("/my")
    @SaCheckLogin
    public Result<PageResult<BookListVO>> my(PageQuery query) {
        return Result.ok(bookListService.myLists(query));
    }

    @GetMapping("/subscribed")
    @SaCheckLogin
    public Result<PageResult<BookListVO>> subscribed(PageQuery query) {
        return Result.ok(bookListService.subscribedLists(query));
    }

    @GetMapping("/{id}")
    public Result<BookListVO> detail(@PathVariable Long id) {
        return Result.ok(bookListService.detail(id));
    }

    @PostMapping
    @SaCheckLogin
    public Result<Long> create(@Valid @RequestBody BookListDTO dto) {
        rateLimiter.check("booklist:" + SecurityUtils.userId(), 10, 60, "创建书单过于频繁，请稍后再试");
        return Result.ok(bookListService.create(dto));
    }

    @PutMapping("/{id}")
    @SaCheckLogin
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody BookListDTO dto) {
        bookListService.update(id, dto);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @SaCheckLogin
    public Result<Void> delete(@PathVariable Long id) {
        bookListService.delete(id);
        return Result.ok();
    }

    @PostMapping("/{id}/items")
    @SaCheckLogin
    public Result<Void> addItem(@PathVariable Long id, @Valid @RequestBody BookListItemDTO dto) {
        bookListService.addItem(id, dto);
        return Result.ok();
    }

    @DeleteMapping("/{id}/items/{bookId}")
    @SaCheckLogin
    public Result<Void> removeItem(@PathVariable Long id, @PathVariable Long bookId) {
        bookListService.removeItem(id, bookId);
        return Result.ok();
    }

    @PostMapping("/{id}/subscribe")
    @SaCheckLogin
    public Result<Map<String, Object>> subscribe(@PathVariable Long id) {
        return Result.ok(bookListService.toggleSubscribe(id));
    }
}
