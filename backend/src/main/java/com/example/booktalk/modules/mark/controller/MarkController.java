package com.example.booktalk.modules.mark.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.mark.service.MarkService;
import com.example.booktalk.modules.mark.vo.BookMarkVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/marks")
@SaCheckLogin
public class MarkController {

    private final MarkService markService;

    public MarkController(MarkService markService) {
        this.markService = markService;
    }

    @PutMapping("/{bookId}")
    public Result<Void> mark(@PathVariable Long bookId, @RequestParam Integer status) {
        markService.setMark(bookId, status);
        return Result.ok();
    }

    @DeleteMapping("/{bookId}")
    public Result<Void> unmark(@PathVariable Long bookId) {
        markService.remove(bookId);
        return Result.ok();
    }

    @GetMapping("/me")
    public Result<PageResult<BookMarkVO>> myMarks(@RequestParam(required = false) Integer status,
                                                  @RequestParam(defaultValue = "1") long current,
                                                  @RequestParam(defaultValue = "12") long size) {
        return Result.ok(markService.myMarks(status, current, size));
    }

    @GetMapping("/me/{bookId}")
    public Result<Integer> myMark(@PathVariable Long bookId) {
        return Result.ok(markService.myMark(bookId));
    }
}