package com.example.booktalk.modules.mark.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.modules.book.entity.Book;
import com.example.booktalk.modules.book.mapper.BookMapper;
import com.example.booktalk.modules.book.service.BookService;
import com.example.booktalk.modules.mark.entity.BookMark;
import com.example.booktalk.modules.mark.mapper.BookMarkMapper;
import com.example.booktalk.modules.mark.vo.BookMarkVO;
import com.example.booktalk.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class MarkService {

    private final BookMarkMapper bookMarkMapper;
    private final BookMapper bookMapper;
    private final BookService bookService;

    public MarkService(BookMarkMapper bookMarkMapper, BookMapper bookMapper, BookService bookService) {
        this.bookMarkMapper = bookMarkMapper;
        this.bookMapper = bookMapper;
        this.bookService = bookService;
    }

    @Transactional
    public void setMark(Long bookId, Integer status) {
        if (status == null || status < 1 || status > 3) {
            throw new BizException("标记状态不合法（1 想读 / 2 在读 / 3 读过）");
        }
        Book book = bookService.requireBook(bookId);
        if (book.getStatus() != null && book.getStatus() == 0) {
            throw new BizException("书籍已下架，无法标记");
        }
        Long userId = SecurityUtils.userId();
        BookMark exists = bookMarkMapper.selectOne(new LambdaQueryWrapper<BookMark>()
                .eq(BookMark::getUserId, userId).eq(BookMark::getBookId, bookId).last("limit 1"));
        if (exists == null) {
            BookMark mark = new BookMark();
            mark.setUserId(userId);
            mark.setBookId(bookId);
            mark.setStatus(status);
            bookMarkMapper.insert(mark);
        } else {
            BookMark update = new BookMark();
            update.setId(exists.getId());
            update.setStatus(status);
            bookMarkMapper.updateById(update);
        }
        bookService.refreshStats(bookId);
    }

    @Transactional
    public void remove(Long bookId) {
        Long userId = SecurityUtils.userId();
        bookMarkMapper.delete(new LambdaQueryWrapper<BookMark>()
                .eq(BookMark::getUserId, userId).eq(BookMark::getBookId, bookId));
        bookService.refreshStats(bookId);
    }

    public Integer myMark(Long bookId) {
        Long userId = SecurityUtils.userIdOrNull();
        if (userId == null) {
            return null;
        }
        BookMark mark = bookMarkMapper.selectOne(new LambdaQueryWrapper<BookMark>()
                .eq(BookMark::getUserId, userId).eq(BookMark::getBookId, bookId).last("limit 1"));
        return mark == null ? null : mark.getStatus();
    }

    public PageResult<BookMarkVO> myMarks(Integer status, long current, long size) {
        Long userId = SecurityUtils.userId();
        LambdaQueryWrapper<BookMark> wrapper = new LambdaQueryWrapper<BookMark>()
                .eq(BookMark::getUserId, userId)
                .orderByDesc(BookMark::getUpdateTime);
        if (status != null) {
            wrapper.eq(BookMark::getStatus, status);
        }
        Page<BookMark> page = bookMarkMapper.selectPage(new Page<>(current, size), wrapper);
        List<BookMark> marks = page.getRecords();
        Map<Long, Book> books = marks.isEmpty() ? Map.of()
                : bookMapper.selectBatchIds(marks.stream().map(BookMark::getBookId)
                .filter(Objects::nonNull).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(Book::getId, b -> b, (a, b) -> a));

        List<BookMarkVO> records = new ArrayList<>();
        for (BookMark mark : marks) {
            BookMarkVO vo = new BookMarkVO();
            vo.setId(mark.getId());
            vo.setUserId(mark.getUserId());
            vo.setBookId(mark.getBookId());
            vo.setStatus(mark.getStatus());
            vo.setCreateTime(mark.getCreateTime());
            vo.setUpdateTime(mark.getUpdateTime());
            Book book = books.get(mark.getBookId());
            if (book != null) {
                vo.setBookTitle(book.getTitle());
                vo.setBookAuthor(book.getAuthor());
                vo.setBookCover(book.getCover());
                vo.setAvgScore(book.getAvgScore());
                vo.setReviewCount(book.getReviewCount());
            }
            records.add(vo);
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }
}
