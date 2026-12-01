package com.example.booktalk.modules.book.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.modules.book.dto.BookDTO;
import com.example.booktalk.modules.book.dto.BookQuery;
import com.example.booktalk.modules.book.entity.Book;
import com.example.booktalk.modules.book.entity.Category;
import com.example.booktalk.modules.book.mapper.BookMapper;
import com.example.booktalk.modules.book.mapper.CategoryMapper;
import com.example.booktalk.modules.book.vo.BookDetailVO;
import com.example.booktalk.modules.book.vo.BookVO;
import com.example.booktalk.modules.booklist.entity.BookListItem;
import com.example.booktalk.modules.booklist.mapper.BookListItemMapper;
import com.example.booktalk.modules.mark.entity.BookMark;
import com.example.booktalk.modules.mark.mapper.BookMarkMapper;
import com.example.booktalk.modules.review.entity.Review;
import com.example.booktalk.modules.review.mapper.ReviewMapper;
import com.example.booktalk.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class BookService {

    private static final long HOT_CACHE_TTL_MS = 60_000L;

    private final BookMapper bookMapper;
    private final CategoryMapper categoryMapper;
    private final BookMarkMapper bookMarkMapper;
    private final ReviewMapper reviewMapper;
    private final BookListItemMapper bookListItemMapper;
    private final ContentGuard contentGuard;

    private final ConcurrentHashMap<String, HotCacheEntry> hotCache = new ConcurrentHashMap<>();

    public BookService(BookMapper bookMapper, CategoryMapper categoryMapper,
                       BookMarkMapper bookMarkMapper, ReviewMapper reviewMapper,
                       BookListItemMapper bookListItemMapper, ContentGuard contentGuard) {
        this.bookMapper = bookMapper;
        this.categoryMapper = categoryMapper;
        this.bookMarkMapper = bookMarkMapper;
        this.reviewMapper = reviewMapper;
        this.bookListItemMapper = bookListItemMapper;
        this.contentGuard = contentGuard;
    }

    // ------------------------------------------------------------------ 查询

    public PageResult<BookVO> page(BookQuery query) {
        LambdaQueryWrapper<Book> wrapper = buildWrapper(query, false);
        Page<Book> page = bookMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        return toPageResult(page);
    }

    public PageResult<BookVO> adminPage(BookQuery query) {
        LambdaQueryWrapper<Book> wrapper = buildWrapper(query, true);
        if (query.getStatus() != null) {
            wrapper.eq(Book::getStatus, query.getStatus());
        }
        Page<Book> page = bookMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        return toPageResult(page);
    }

    private LambdaQueryWrapper<Book> buildWrapper(BookQuery query, boolean admin) {
        LambdaQueryWrapper<Book> wrapper = new LambdaQueryWrapper<>();
        if (!admin) {
            wrapper.eq(Book::getStatus, 1);
        }
        if (StringUtils.isNotBlank(query.getKeyword())) {
            String kw = query.getKeyword().trim();
            wrapper.and(w -> w.like(Book::getTitle, kw).or().like(Book::getAuthor, kw));
        }
        if (StringUtils.isNotBlank(query.getAuthor())) {
            wrapper.like(Book::getAuthor, query.getAuthor().trim());
        }
        if (query.getCategoryId() != null) {
            List<Long> categoryIds = resolveCategoryAndChildren(query.getCategoryId());
            if (categoryIds.size() == 1) {
                wrapper.eq(Book::getCategoryId, categoryIds.get(0));
            } else {
                wrapper.in(Book::getCategoryId, categoryIds);
            }
        }
        if (query.getMinScore() != null) {
            wrapper.ge(Book::getAvgScore, BigDecimal.valueOf(query.getMinScore()));
        }
        if (query.getMaxScore() != null) {
            wrapper.le(Book::getAvgScore, BigDecimal.valueOf(query.getMaxScore()));
        }
        if (query.getMinReviews() != null && query.getMinReviews() > 0) {
            wrapper.ge(Book::getReviewCount, query.getMinReviews());
        }
        if (query.getMinMarks() != null && query.getMinMarks() > 0) {
            wrapper.ge(Book::getMarkCount, query.getMinMarks());
        }
        if (Boolean.TRUE.equals(query.getHasSource())) {
            wrapper.isNotNull(Book::getSourceUrl).ne(Book::getSourceUrl, "");
        }
        if (StringUtils.isNotBlank(query.getTimeRange())) {
            LocalDateTime now = LocalDateTime.now();
            switch (query.getTimeRange().trim()) {
                case "7d" -> wrapper.ge(Book::getCreateTime, now.minusDays(7));
                case "30d" -> wrapper.ge(Book::getCreateTime, now.minusDays(30));
                case "90d" -> wrapper.ge(Book::getCreateTime, now.minusDays(90));
                default -> { }
            }
        }
        String sortBy = query.getSortBy() == null ? "new" : query.getSortBy();
        switch (sortBy) {
            case "score" -> wrapper.orderByDesc(Book::getAvgScore).orderByDesc(Book::getReviewCount);
            case "hot" -> wrapper.orderByDesc(Book::getMarkCount).orderByDesc(Book::getAvgScore);
            case "review" -> wrapper.orderByDesc(Book::getReviewCount);
            default -> wrapper.orderByDesc(Book::getCreateTime);
        }
        return wrapper;
    }

    private List<Long> resolveCategoryAndChildren(Long categoryId) {
        List<Category> all = categoryMapper.selectList(null);
        if (all == null || all.isEmpty()) {
            return List.of(categoryId);
        }
        Map<Long, List<Long>> childrenMap = new HashMap<>();
        for (Category c : all) {
            long pid = c.getParentId() == null ? 0L : c.getParentId();
            childrenMap.computeIfAbsent(pid, k -> new ArrayList<>()).add(c.getId());
        }
        List<Long> result = new ArrayList<>();
        Set<Long> visited = new HashSet<>();
        Deque<Long> queue = new ArrayDeque<>();
        queue.add(categoryId);
        while (!queue.isEmpty()) {
            Long curr = queue.poll();
            if (!visited.add(curr)) {
                continue;
            }
            result.add(curr);
            List<Long> children = childrenMap.get(curr);
            if (children != null) {
                queue.addAll(children);
            }
        }
        return result;
    }

    private PageResult<BookVO> toPageResult(Page<Book> page) {
        List<BookVO> records = toVOList(page.getRecords());
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public List<BookVO> hot(int limit) {
        return hot(limit, "score");
    }

    public List<BookVO> hot(int limit, String sortBy) {
        int safeLimit = Math.max(1, Math.min(limit, 20));
        String mode = StringUtils.isBlank(sortBy) ? "score" : sortBy.trim();
        String cacheKey = mode + ":" + safeLimit;
        HotCacheEntry cached = hotCache.get(cacheKey);
        long now = System.currentTimeMillis();
        List<Book> books;
        if (cached != null && now - cached.timestamp < HOT_CACHE_TTL_MS) {
            books = cached.books;
        } else {
            LambdaQueryWrapper<Book> wrapper = new LambdaQueryWrapper<Book>()
                    .eq(Book::getStatus, 1)
                    .gt(Book::getReviewCount, 0);
            switch (mode) {
                case "mark" -> wrapper.orderByDesc(Book::getMarkCount).orderByDesc(Book::getAvgScore);
                case "review" -> wrapper.orderByDesc(Book::getReviewCount).orderByDesc(Book::getAvgScore);
                default -> wrapper.orderByDesc(Book::getAvgScore).orderByDesc(Book::getMarkCount);
            }
            wrapper.last("limit " + safeLimit);
            books = bookMapper.selectList(wrapper);
            hotCache.put(cacheKey, new HotCacheEntry(books, now));
        }
        return toVOList(books);
    }

    public void evictHotCache() {
        hotCache.clear();
    }

    public BookDetailVO detail(Long id) {
        Book book = bookMapper.selectById(id);
        if (book == null || (book.getStatus() != null && book.getStatus() == 0 && !SecurityUtils.isAdmin())) {
            throw new BizException(404, "书籍不存在或已下架");
        }
        BookDetailVO vo = new BookDetailVO();
        vo.setId(book.getId());
        vo.setTitle(book.getTitle());
        vo.setAuthor(book.getAuthor());
        vo.setIntro(book.getIntro());
        vo.setCover(book.getCover());
        vo.setCategoryId(book.getCategoryId());
        vo.setSourceUrl(book.getSourceUrl());
        vo.setAvgScore(book.getAvgScore());
        vo.setMarkCount(book.getMarkCount());
        vo.setReviewCount(book.getReviewCount());
        vo.setSubmitterId(book.getSubmitterId());
        vo.setStatus(book.getStatus());
        vo.setCreateTime(book.getCreateTime());
        vo.setUpdateTime(book.getUpdateTime());
        vo.setCategoryName(categoryName(book.getCategoryId()));

        Map<Integer, Long> markCounts = countMarksByStatus(id);
        vo.setWantCount(markCounts.getOrDefault(1, 0L));
        vo.setReadingCount(markCounts.getOrDefault(2, 0L));
        vo.setReadCount(markCounts.getOrDefault(3, 0L));
        vo.setListCount(bookListItemMapper.selectCount(new LambdaQueryWrapper<BookListItem>()
                .eq(BookListItem::getBookId, id)
                .inSql(BookListItem::getListId, "select id from book_list where is_public = 1 and deleted = 0")));
        vo.setMyMark(myMark(id));
        return vo;
    }

    private Map<Integer, Long> countMarksByStatus(Long bookId) {
        Map<Integer, Long> counts = new HashMap<>();
        List<Map<String, Object>> rows = bookMarkMapper.selectMaps(new QueryWrapper<BookMark>()
                .select("status AS s", "COUNT(*) AS c")
                .eq("book_id", bookId)
                .groupBy("status"));
        for (Map<String, Object> row : rows) {
            Object s = row.get("s");
            Object c = row.get("c");
            if (s != null && c != null) {
                counts.put(Integer.parseInt(s.toString()), Long.parseLong(c.toString()));
            }
        }
        return counts;
    }

    private Integer myMark(Long bookId) {
        Long userId = SecurityUtils.userIdOrNull();
        if (userId == null) {
            return null;
        }
        BookMark mark = bookMarkMapper.selectOne(new LambdaQueryWrapper<BookMark>()
                .eq(BookMark::getUserId, userId).eq(BookMark::getBookId, bookId).last("limit 1"));
        return mark == null ? null : mark.getStatus();
    }

    public Book requireBook(Long id) {
        Book book = bookMapper.selectById(id);
        if (book == null) {
            throw new BizException(404, "书籍不存在");
        }
        return book;
    }

    // ------------------------------------------------------------------ 维护（管理员）

    @Transactional
    public Long create(BookDTO dto) {
        validateCategory(dto.getCategoryId());
        if (dto.getStatus() != null && dto.getStatus() != 0 && dto.getStatus() != 1) {
            throw new BizException("书籍状态取值不合法");
        }
        Book book = new Book();
        apply(book, dto);
        book.setAvgScore(BigDecimal.ZERO);
        book.setMarkCount(0);
        book.setReviewCount(0);
        book.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        bookMapper.insert(book);
        evictHotCache();
        return book.getId();
    }

    @Transactional
    public void update(Long id, BookDTO dto) {
        Book book = requireBook(id);
        validateCategory(dto.getCategoryId());
        if (dto.getStatus() != null && dto.getStatus() != 0 && dto.getStatus() != 1) {
            throw new BizException("书籍状态取值不合法");
        }
        apply(book, dto);
        Integer nextStatus = dto.getStatus() != null ? dto.getStatus() : book.getStatus();
        bookMapper.update(null, new LambdaUpdateWrapper<Book>()
                .eq(Book::getId, id)
                .set(Book::getTitle, book.getTitle())
                .set(Book::getAuthor, book.getAuthor())
                .set(Book::getIntro, book.getIntro())
                .set(Book::getCover, book.getCover())
                .set(Book::getCategoryId, book.getCategoryId())
                .set(Book::getSourceUrl, book.getSourceUrl())
                .set(Book::getStatus, nextStatus));
        evictHotCache();
    }

    @Transactional
    public void setStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException("书籍状态取值不合法（0 下架 / 1 上架）");
        }
        requireBook(id);
        bookMapper.update(null, new LambdaUpdateWrapper<Book>()
                .eq(Book::getId, id).set(Book::getStatus, status));
        evictHotCache();
    }

    @Transactional
    public void delete(Long id) {
        requireBook(id);
        bookMapper.deleteById(id);
        evictHotCache();
    }

    private void apply(Book book, BookDTO dto) {
        contentGuard.checkSensitive(dto.getTitle(), dto.getAuthor(), dto.getIntro());
        book.setTitle(dto.getTitle().trim());
        book.setAuthor(dto.getAuthor().trim());
        book.setIntro(dto.getIntro());
        book.setCover(contentGuard.validateImageUrl(dto.getCover(), "封面地址"));
        book.setCategoryId(dto.getCategoryId());
        book.setSourceUrl(contentGuard.validateHttpUrl(dto.getSourceUrl(), "来源链接"));
    }

    private void validateCategory(Long categoryId) {
        if (categoryId != null && categoryMapper.selectById(categoryId) == null) {
            throw new BizException("分类不存在");
        }
    }

    // ------------------------------------------------------------------ 派生字段重算

    @Transactional
    public void refreshStats(Long bookId) {
        List<Map<String, Object>> statsRows = reviewMapper.selectMaps(new QueryWrapper<Review>()
                .select("COUNT(*) AS cnt", "AVG(score) AS avg_score")
                .eq("book_id", bookId)
                .eq("status", 1)
                .eq("deleted", 0));
        long reviewCount = 0;
        BigDecimal avg = BigDecimal.ZERO;
        if (statsRows != null && !statsRows.isEmpty() && statsRows.get(0) != null) {
            Object cntObj = statsRows.get(0).get("cnt");
            Object avgObj = statsRows.get(0).get("avg_score");
            if (cntObj != null) {
                reviewCount = Long.parseLong(cntObj.toString());
            }
            if (reviewCount > 0 && avgObj != null) {
                avg = new BigDecimal(avgObj.toString()).setScale(1, RoundingMode.HALF_UP);
            }
        }
        Long marks = bookMarkMapper.selectCount(new LambdaQueryWrapper<BookMark>()
                .eq(BookMark::getBookId, bookId));
        bookMapper.update(null, new LambdaUpdateWrapper<Book>()
                .eq(Book::getId, bookId)
                .set(Book::getAvgScore, avg)
                .set(Book::getReviewCount, (int) reviewCount)
                .set(Book::getMarkCount, marks == null ? 0 : marks.intValue()));
        evictHotCache();
    }

    // ------------------------------------------------------------------ VO 装配

    public List<BookVO> toVOList(List<Book> books) {
        if (books == null || books.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, String> categories = categoryMap(books.stream()
                .map(Book::getCategoryId).filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<Long, Integer> marks = myMarks(books.stream().map(Book::getId).collect(Collectors.toSet()));
        return books.stream().map(book -> {
            BookVO vo = new BookVO();
            vo.setId(book.getId());
            vo.setTitle(book.getTitle());
            vo.setAuthor(book.getAuthor());
            vo.setIntro(book.getIntro());
            vo.setCover(book.getCover());
            vo.setCategoryId(book.getCategoryId());
            vo.setSourceUrl(book.getSourceUrl());
            vo.setAvgScore(book.getAvgScore());
            vo.setMarkCount(book.getMarkCount());
            vo.setReviewCount(book.getReviewCount());
            vo.setSubmitterId(book.getSubmitterId());
            vo.setStatus(book.getStatus());
            vo.setCreateTime(book.getCreateTime());
            vo.setUpdateTime(book.getUpdateTime());
            vo.setCategoryName(categories.get(book.getCategoryId()));
            vo.setMyMark(marks.get(book.getId()));
            return vo;
        }).collect(Collectors.toList());
    }

    private Map<Long, Integer> myMarks(Collection<Long> bookIds) {
        Map<Long, Integer> result = new HashMap<>();
        Long userId = SecurityUtils.userIdOrNull();
        if (userId == null || bookIds.isEmpty()) {
            return result;
        }
        List<BookMark> marks = bookMarkMapper.selectList(new LambdaQueryWrapper<BookMark>()
                .eq(BookMark::getUserId, userId).in(BookMark::getBookId, bookIds));
        marks.forEach(m -> result.put(m.getBookId(), m.getStatus()));
        return result;
    }

    private Map<Long, String> categoryMap(Collection<Long> ids) {
        Map<Long, String> map = new HashMap<>();
        if (ids.isEmpty()) {
            return map;
        }
        categoryMapper.selectBatchIds(ids).forEach(c -> map.put(c.getId(), c.getName()));
        return map;
    }

    public String categoryName(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        Category c = categoryMapper.selectById(categoryId);
        return c == null ? null : c.getName();
    }

    private record HotCacheEntry(List<Book> books, long timestamp) {
    }
}
