package com.example.booktalk.modules.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.admin.service.AdminLogService;
import com.example.booktalk.modules.book.dto.BookDTO;
import com.example.booktalk.modules.book.dto.BookQuery;
import com.example.booktalk.modules.book.entity.Category;
import com.example.booktalk.modules.book.service.BookService;
import com.example.booktalk.modules.book.service.CategoryService;
import com.example.booktalk.modules.book.vo.BookVO;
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

@RestController
@RequestMapping("/api/admin")
@SaCheckRole("admin")
public class AdminBookController {

    private final BookService bookService;
    private final CategoryService categoryService;
    private final AdminLogService adminLogService;

    public AdminBookController(BookService bookService, CategoryService categoryService,
                               AdminLogService adminLogService) {
        this.bookService = bookService;
        this.categoryService = categoryService;
        this.adminLogService = adminLogService;
    }

    @GetMapping("/books")
    public Result<PageResult<BookVO>> list(BookQuery query) {
        return Result.ok(bookService.adminPage(query));
    }

    @PostMapping("/books")
    public Result<Long> create(@Valid @RequestBody BookDTO dto) {
        Long id = bookService.create(dto);
        adminLogService.log("book", "新增书籍", "book", id, dto.getTitle());
        return Result.ok(id);
    }

    @PutMapping("/books/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody BookDTO dto) {
        bookService.update(id, dto);
        adminLogService.log("book", "修改书籍", "book", id, dto.getTitle());
        return Result.ok();
    }

    @DeleteMapping("/books/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        bookService.delete(id);
        adminLogService.log("book", "删除书籍", "book", id, null);
        return Result.ok();
    }

    @PutMapping("/books/{id}/status")
    public Result<Void> status(@PathVariable Long id, @RequestParam Integer status) {
        bookService.setStatus(id, status);
        adminLogService.log("book", status == 1 ? "上架书籍" : "下架书籍", "book", id, null);
        return Result.ok();
    }

    @PostMapping("/categories")
    public Result<Long> createCategory(@RequestBody Category category) {
        Long id = categoryService.create(category);
        adminLogService.log("category", "新增分类", "category", id, category.getName());
        return Result.ok(id);
    }

    @PutMapping("/categories/{id}")
    public Result<Void> updateCategory(@PathVariable Long id, @RequestBody Category category) {
        categoryService.update(id, category);
        adminLogService.log("category", "修改分类", "category", id, category.getName());
        return Result.ok();
    }

    @DeleteMapping("/categories/{id}")
    public Result<Void> deleteCategory(@PathVariable Long id) {
        categoryService.delete(id);
        adminLogService.log("category", "删除分类", "category", id, null);
        return Result.ok();
    }
}