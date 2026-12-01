package com.example.booktalk.modules.book.controller;

import com.example.booktalk.common.PageResult;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.book.dto.BookQuery;
import com.example.booktalk.modules.book.service.BookService;
import com.example.booktalk.modules.book.vo.BookDetailVO;
import com.example.booktalk.modules.book.vo.BookVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @GetMapping
    public Result<PageResult<BookVO>> list(BookQuery query) {
        return Result.ok(bookService.page(query));
    }

    @GetMapping("/hot")
    public Result<List<BookVO>> hot(@RequestParam(defaultValue = "8") int limit,
                                    @RequestParam(defaultValue = "score") String sortBy) {
        return Result.ok(bookService.hot(limit, sortBy));
    }

    @GetMapping("/{id}")
    public Result<BookDetailVO> detail(@PathVariable Long id) {
        return Result.ok(bookService.detail(id));
    }
}