package com.example.booktalk.modules.recommend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.modules.admin.service.AdminLogService;
import com.example.booktalk.modules.book.entity.Book;
import com.example.booktalk.modules.book.mapper.BookMapper;
import com.example.booktalk.modules.book.mapper.CategoryMapper;
import com.example.booktalk.modules.book.service.BookService;
import com.example.booktalk.modules.message.service.NotificationService;
import com.example.booktalk.modules.point.service.PointService;
import com.example.booktalk.modules.recommend.dto.RecommendDTO;
import com.example.booktalk.modules.recommend.entity.Recommend;
import com.example.booktalk.modules.recommend.mapper.RecommendMapper;
import com.example.booktalk.modules.recommend.vo.RecommendVO;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.service.UserService;
import com.example.booktalk.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class RecommendService {

    private final RecommendMapper recommendMapper;
    private final BookMapper bookMapper;
    private final CategoryMapper categoryMapper;
    private final UserService userService;
    private final AdminLogService adminLogService;
    private final BookService bookService;
    private final ContentGuard contentGuard;
    private final PointService pointService;
    private final NotificationService notificationService;

    public RecommendService(RecommendMapper recommendMapper, BookMapper bookMapper,
                            CategoryMapper categoryMapper, UserService userService,
                            AdminLogService adminLogService, BookService bookService,
                            ContentGuard contentGuard, PointService pointService,
                            NotificationService notificationService) {
        this.recommendMapper = recommendMapper;
        this.bookMapper = bookMapper;
        this.categoryMapper = categoryMapper;
        this.userService = userService;
        this.adminLogService = adminLogService;
        this.bookService = bookService;
        this.contentGuard = contentGuard;
        this.pointService = pointService;
        this.notificationService = notificationService;
    }

    // ------------------------------------------------------------------ 去重检测

    public Map<String, Object> check(String title, String author) {
        Map<String, Object> data = new HashMap<>();
        data.put("exists", false);
        if (StringUtils.isBlank(title) || StringUtils.isBlank(author)) {
            return data;
        }
        Book book = findBook(title.trim(), author.trim());
        if (book != null) {
            data.put("exists", true);
            data.put("bookId", book.getId());
            data.put("bookTitle", book.getTitle());
            return data;
        }
        Recommend pending = recommendMapper.selectOne(new LambdaQueryWrapper<Recommend>()
                .eq(Recommend::getTitle, title.trim())
                .eq(Recommend::getAuthor, author.trim())
                .eq(Recommend::getStatus, 0)
                .last("limit 1"));
        if (pending != null) {
            data.put("pending", true);
            data.put("recommendId", pending.getId());
            data.put("message", "该书已被其他书友提交，正在审核中");
        }
        return data;
    }

    private Book findBook(String title, String author) {
        return bookMapper.selectOne(new LambdaQueryWrapper<Book>()
                .eq(Book::getTitle, title).eq(Book::getAuthor, author).last("limit 1"));
    }

    // ------------------------------------------------------------------ 提交 / 我的推荐

    @Transactional
    public Long submit(RecommendDTO dto) {
        String title = dto.getTitle().trim();
        String author = dto.getAuthor().trim();
        contentGuard.checkSensitive(title, author, dto.getIntro());
        String safeSourceUrl = contentGuard.validateHttpUrl(dto.getSourceUrl(), "来源链接");
        String safeCover = contentGuard.validateImageUrl(dto.getCover(), "封面地址");
        if (dto.getCategoryId() != null && categoryMapper.selectById(dto.getCategoryId()) == null) {
            throw new BizException("所选分类不存在");
        }

        Book exists = findBook(title, author);
        if (exists != null) {
            throw new BizException("《" + exists.getTitle() + "》已在书库中，无需重复推荐");
        }
        Recommend pending = recommendMapper.selectOne(new LambdaQueryWrapper<Recommend>()
                .eq(Recommend::getTitle, title).eq(Recommend::getAuthor, author)
                .eq(Recommend::getStatus, 0).last("limit 1"));
        if (pending != null) {
            throw new BizException("该书已在审核队列中，请耐心等待审核结果");
        }
        Recommend recommend = new Recommend();
        recommend.setUserId(SecurityUtils.userId());
        recommend.setTitle(title);
        recommend.setAuthor(author);
        recommend.setIntro(dto.getIntro());
        recommend.setCover(safeCover);
        recommend.setSourceUrl(safeSourceUrl);
        recommend.setCategoryId(dto.getCategoryId());
        recommend.setStatus(0);
        recommendMapper.insert(recommend);
        return recommend.getId();
    }

    public PageResult<RecommendVO> myPage(PageQuery query) {
        LambdaQueryWrapper<Recommend> wrapper = new LambdaQueryWrapper<Recommend>()
                .eq(Recommend::getUserId, SecurityUtils.userId())
                .orderByDesc(Recommend::getCreateTime);
        Page<Recommend> page = recommendMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        return toPage(page);
    }

    public PageResult<RecommendVO> adminPage(PageQuery query, Integer status) {
        LambdaQueryWrapper<Recommend> wrapper = new LambdaQueryWrapper<Recommend>()
                .orderByDesc(Recommend::getCreateTime);
        if (status != null) {
            wrapper.eq(Recommend::getStatus, status);
        }
        if (StringUtils.isNotBlank(query.getKeyword())) {
            String kw = query.getKeyword().trim();
            wrapper.and(w -> w.like(Recommend::getTitle, kw).or().like(Recommend::getAuthor, kw));
        }
        Page<Recommend> page = recommendMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        return toPage(page);
    }

    // ------------------------------------------------------------------ 审核

    @Transactional
    public Long approve(Long id) {
        Recommend recommend = require(id);
        if (recommend.getStatus() != null && recommend.getStatus() != 0) {
            throw new BizException("该推荐已审核，请勿重复操作");
        }
        Book exists = findBook(recommend.getTitle(), recommend.getAuthor());
        if (exists != null) {
            throw new BizException("书库中已存在《" + exists.getTitle() + "》，无法重复入库");
        }
        Long categoryId = recommend.getCategoryId();
        if (categoryId != null && categoryMapper.selectById(categoryId) == null) {
            categoryId = null;
        }
        Book book = new Book();
        book.setTitle(recommend.getTitle());
        book.setAuthor(recommend.getAuthor());
        book.setIntro(recommend.getIntro());
        book.setCover(contentGuard.validateImageUrl(recommend.getCover(), "封面地址"));
        book.setCategoryId(categoryId);
        book.setSourceUrl(contentGuard.validateHttpUrl(recommend.getSourceUrl(), "来源链接"));
        book.setAvgScore(BigDecimal.ZERO);
        book.setMarkCount(0);
        book.setReviewCount(0);
        book.setSubmitterId(recommend.getUserId());
        book.setStatus(1);
        bookMapper.insert(book);
        bookService.evictHotCache();

        recommendMapper.update(null, new LambdaUpdateWrapper<Recommend>()
                .eq(Recommend::getId, id)
                .set(Recommend::getStatus, 1)
                .set(Recommend::getBookId, book.getId())
                .set(Recommend::getRejectReason, null));
        adminLogService.log("recommend", "通过书籍推荐", "recommend", id,
                "生成书籍《" + book.getTitle() + "》#" + book.getId());
        boolean awarded = pointService.award(recommend.getUserId(), "recommend_approved", 30,
                "recommend", id, "推荐书籍《" + book.getTitle() + "》入库", true, 0);
        String msg = awarded
                ? "你推荐的《" + book.getTitle() + "》已通过审核并正式上架，积分 +30"
                : "你推荐的《" + book.getTitle() + "》已通过审核并正式上架";
        notificationService.send(recommend.getUserId(), SecurityUtils.userIdOrNull(), "recommend",
                "书籍推荐已通过审核", msg, "book", book.getId());
        return book.getId();
    }

    @Transactional
    public void reject(Long id, String reason) {
        if (StringUtils.isBlank(reason)) {
            throw new BizException("驳回时必须填写驳回理由");
        }
        String trimmed = reason.trim();
        if (trimmed.length() > 255) {
            throw new BizException("驳回理由不能超过 255 个字符");
        }
        Recommend recommend = require(id);
        if (recommend.getStatus() != null && recommend.getStatus() != 0) {
            throw new BizException("该推荐已审核，请勿重复操作");
        }
        recommendMapper.update(null, new LambdaUpdateWrapper<Recommend>()
                .eq(Recommend::getId, id)
                .set(Recommend::getStatus, 2)
                .set(Recommend::getRejectReason, trimmed));
        adminLogService.log("recommend", "驳回书籍推荐", "recommend", id, trimmed);
        notificationService.send(recommend.getUserId(), SecurityUtils.userIdOrNull(), "recommend",
                "书籍推荐未通过审核",
                "你推荐的《" + recommend.getTitle() + "》被驳回：" + trimmed,
                "recommend", id);
    }

    public Recommend require(Long id) {
        Recommend recommend = recommendMapper.selectById(id);
        if (recommend == null) {
            throw new BizException(404, "推荐记录不存在");
        }
        return recommend;
    }

    public long countPending() {
        return recommendMapper.selectCount(new LambdaQueryWrapper<Recommend>()
                .eq(Recommend::getStatus, 0));
    }

    // ------------------------------------------------------------------ VO

    private PageResult<RecommendVO> toPage(Page<Recommend> page) {
        List<Recommend> records = page.getRecords();
        List<RecommendVO> vos = new ArrayList<>();
        if (!records.isEmpty()) {
            Map<Long, User> users = userService.mapByIds(records.stream()
                    .map(Recommend::getUserId).collect(Collectors.toSet()));
            Map<Long, String> categories = categoryMap(records.stream()
                    .map(Recommend::getCategoryId).filter(Objects::nonNull)
                    .collect(Collectors.toSet()));
            Map<Long, BigDecimal> bookScores = bookScores(records.stream()
                    .map(Recommend::getBookId).filter(Objects::nonNull)
                    .collect(Collectors.toSet()));
            for (Recommend record : records) {
                RecommendVO vo = new RecommendVO();
                vo.setId(record.getId());
                vo.setUserId(record.getUserId());
                vo.setTitle(record.getTitle());
                vo.setAuthor(record.getAuthor());
                vo.setIntro(record.getIntro());
                vo.setCover(record.getCover());
                vo.setSourceUrl(record.getSourceUrl());
                vo.setCategoryId(record.getCategoryId());
                vo.setStatus(record.getStatus());
                vo.setRejectReason(record.getRejectReason());
                vo.setBookId(record.getBookId());
                vo.setCreateTime(record.getCreateTime());
                vo.setUpdateTime(record.getUpdateTime());
                User user = users.get(record.getUserId());
                vo.setNickname(user == null ? "已注销用户"
                        : StringUtils.isBlank(user.getNickname()) ? user.getUsername() : user.getNickname());
                vo.setCategoryName(categories.get(record.getCategoryId()));
                vo.setBookAvgScore(bookScores.get(record.getBookId()));
                vos.add(vo);
            }
        }
        return PageResult.of(vos, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private Map<Long, String> categoryMap(java.util.Collection<Long> ids) {
        Map<Long, String> map = new HashMap<>();
        if (ids.isEmpty()) {
            return map;
        }
        categoryMapper.selectBatchIds(ids).forEach(c -> map.put(c.getId(), c.getName()));
        return map;
    }

    private Map<Long, BigDecimal> bookScores(java.util.Collection<Long> ids) {
        Map<Long, BigDecimal> map = new HashMap<>();
        if (ids.isEmpty()) {
            return map;
        }
        for (Book book : bookMapper.selectBatchIds(ids)) {
            map.put(book.getId(), book.getAvgScore());
        }
        return map;
    }
}
