package com.example.booktalk.modules.review.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.modules.book.entity.Book;
import com.example.booktalk.modules.book.mapper.BookMapper;
import com.example.booktalk.modules.book.service.BookService;
import com.example.booktalk.modules.review.dto.ReviewDTO;
import com.example.booktalk.modules.review.dto.ReviewReplyDTO;
import com.example.booktalk.modules.review.entity.Review;
import com.example.booktalk.modules.review.entity.ReviewLike;
import com.example.booktalk.modules.review.entity.ReviewReply;
import com.example.booktalk.modules.review.mapper.ReviewLikeMapper;
import com.example.booktalk.modules.review.mapper.ReviewMapper;
import com.example.booktalk.modules.review.mapper.ReviewReplyMapper;
import com.example.booktalk.modules.review.vo.ReviewReplyVO;
import com.example.booktalk.modules.review.vo.ReviewVO;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.service.UserService;
import com.example.booktalk.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class ReviewService {

    private final ReviewMapper reviewMapper;
    private final ReviewLikeMapper reviewLikeMapper;
    private final ReviewReplyMapper reviewReplyMapper;
    private final BookMapper bookMapper;
    private final UserService userService;
    private final BookService bookService;
    private final ContentGuard contentGuard;
    private final ConcurrentHashMap<String, Object> saveLocks = new ConcurrentHashMap<>();

    public ReviewService(ReviewMapper reviewMapper, ReviewLikeMapper reviewLikeMapper,
                         ReviewReplyMapper reviewReplyMapper, BookMapper bookMapper,
                         UserService userService, BookService bookService,
                         ContentGuard contentGuard) {
        this.reviewMapper = reviewMapper;
        this.reviewLikeMapper = reviewLikeMapper;
        this.reviewReplyMapper = reviewReplyMapper;
        this.bookMapper = bookMapper;
        this.userService = userService;
        this.bookService = bookService;
        this.contentGuard = contentGuard;
    }

    // ------------------------------------------------------------------ 列表

    public PageResult<ReviewVO> page(Long bookId, String sortBy, long current, long size) {
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<Review>()
                .eq(Review::getBookId, bookId)
                .eq(Review::getStatus, 1);
        switch (sortBy == null ? "time" : sortBy) {
            case "hot" -> wrapper.orderByDesc(Review::getLikeCount).orderByDesc(Review::getCreateTime);
            case "featured" -> wrapper.orderByDesc(Review::getFeatured).orderByDesc(Review::getLikeCount);
            case "long" -> wrapper.apply("CHAR_LENGTH(content) >= 200")
                    .orderByDesc(Review::getLikeCount).orderByDesc(Review::getCreateTime);
            case "short" -> wrapper.apply("CHAR_LENGTH(content) < 200")
                    .orderByDesc(Review::getCreateTime);
            default -> wrapper.orderByDesc(Review::getCreateTime);
        }
        Page<Review> page = reviewMapper.selectPage(new Page<>(current, size), wrapper);
        List<ReviewVO> records = assemble(page.getRecords(), true);
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public PageResult<ReviewVO> myPage(PageQuery query) {
        Long userId = SecurityUtils.userId();
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<Review>()
                .eq(Review::getUserId, userId)
                .orderByDesc(Review::getCreateTime);
        Page<Review> page = reviewMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        List<ReviewVO> records = assemble(page.getRecords(), false);
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public ReviewVO myByBook(Long bookId) {
        Long userId = SecurityUtils.userId();
        Review review = reviewMapper.selectOne(new LambdaQueryWrapper<Review>()
                .eq(Review::getUserId, userId)
                .eq(Review::getBookId, bookId)
                .last("limit 1"));
        if (review == null) {
            return null;
        }
        return assemble(List.of(review), false).get(0);
    }

    public PageResult<ReviewVO> adminPage(PageQuery query, Integer status, Long bookId) {
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<Review>()
                .orderByDesc(Review::getCreateTime);
        if (status != null) {
            wrapper.eq(Review::getStatus, status);
        }
        if (bookId != null) {
            wrapper.eq(Review::getBookId, bookId);
        }
        if (StringUtils.isNotBlank(query.getKeyword())) {
            wrapper.like(Review::getContent, query.getKeyword().trim());
        }
        Page<Review> page = reviewMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        List<ReviewVO> records = assemble(page.getRecords(), false);
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    // ------------------------------------------------------------------ 写操作

    @Transactional
    public Long save(ReviewDTO dto) {
        Long userId = SecurityUtils.userId();
        String content = dto.getContent().trim();
        contentGuard.checkSensitive(content);
        Book book = bookService.requireBook(dto.getBookId());
        if (book.getStatus() != null && book.getStatus() == 0) {
            throw new BizException("书籍已下架，暂不能发表书评");
        }
        Object lock = saveLocks.computeIfAbsent(userId + ":" + dto.getBookId(), k -> new Object());
        synchronized (lock) {
            Review exists = reviewMapper.selectOne(new LambdaQueryWrapper<Review>()
                    .eq(Review::getUserId, userId).eq(Review::getBookId, dto.getBookId()).last("limit 1"));
            if (exists != null) {
                if (exists.getStatus() != null && exists.getStatus() == 0) {
                    throw new BizException("该书评已被管理员隐藏，暂不可修改");
                }
                Review update = new Review();
                update.setId(exists.getId());
                update.setScore(dto.getScore());
                update.setContent(content);
                reviewMapper.updateById(update);
                bookService.refreshStats(dto.getBookId());
                return exists.getId();
            }
            Review review = new Review();
            review.setUserId(userId);
            review.setBookId(dto.getBookId());
            review.setScore(dto.getScore());
            review.setContent(content);
            review.setLikeCount(0);
            review.setReplyCount(0);
            review.setFeatured(0);
            review.setStatus(1);
            reviewMapper.insert(review);
            bookService.refreshStats(dto.getBookId());
            return review.getId();
        }
    }

    @Transactional
    public void delete(Long id) {
        Review review = require(id);
        SecurityUtils.checkOwnerOrAdmin(review.getUserId());
        reviewMapper.deleteById(id);
        // 书评下架后其回复一并隐藏
        reviewReplyMapper.delete(new LambdaQueryWrapper<ReviewReply>().eq(ReviewReply::getReviewId, id));
        bookService.refreshStats(review.getBookId());
    }

    @Transactional
    public Map<String, Object> like(Long id) {
        Review review = require(id);
        if (review.getStatus() != null && review.getStatus() == 0) {
            throw new BizException("该评价已被隐藏");
        }
        Long userId = SecurityUtils.userId();
        ReviewLike exists = reviewLikeMapper.selectOne(new LambdaQueryWrapper<ReviewLike>()
                .eq(ReviewLike::getReviewId, id).eq(ReviewLike::getUserId, userId).last("limit 1"));
        boolean liked;
        if (exists == null) {
            ReviewLike like = new ReviewLike();
            like.setReviewId(id);
            like.setUserId(userId);
            reviewLikeMapper.insert(like);
            liked = true;
        } else {
            reviewLikeMapper.deleteById(exists.getId());
            liked = false;
        }
        Long count = reviewLikeMapper.selectCount(new LambdaQueryWrapper<ReviewLike>()
                .eq(ReviewLike::getReviewId, id));
        reviewMapper.update(null, new LambdaUpdateWrapper<Review>()
                .eq(Review::getId, id).set(Review::getLikeCount, count == null ? 0 : count));
        Map<String, Object> data = new HashMap<>();
        data.put("liked", liked);
        data.put("likeCount", count == null ? 0 : count);
        return data;
    }

    @Transactional
    public ReviewReplyVO reply(Long reviewId, ReviewReplyDTO dto) {
        Review review = require(reviewId);
        if (review.getStatus() != null && review.getStatus() == 0) {
            throw new BizException("该评价已被隐藏");
        }
        String content = dto.getContent().trim();
        contentGuard.checkSensitive(content);
        Long parentId = dto.getParentId() == null ? 0L : dto.getParentId();
        ReviewReply parent = null;
        if (parentId > 0) {
            parent = reviewReplyMapper.selectById(parentId);
            if (parent == null || !Objects.equals(parent.getReviewId(), reviewId)) {
                throw new BizException("回复的评论不存在");
            }
        }
        ReviewReply reply = new ReviewReply();
        reply.setReviewId(reviewId);
        reply.setUserId(SecurityUtils.userId());
        reply.setParentId(parentId);
        reply.setContent(content);
        reviewReplyMapper.insert(reply);
        refreshReplyCount(reviewId);

        User user = userService.findById(reply.getUserId());
        ReviewReplyVO vo = new ReviewReplyVO();
        BeanUtil.copyProperties(reply, vo);
        vo.setNickname(displayName(user));
        vo.setAvatar(user == null ? null : user.getAvatar());
        if (parent != null) {
            User parentUser = userService.findById(parent.getUserId());
            vo.setReplyToNickname(displayName(parentUser));
        }
        return vo;
    }

    public List<ReviewReplyVO> listReplies(Long reviewId) {
        List<ReviewReply> replies = reviewReplyMapper.selectList(new LambdaQueryWrapper<ReviewReply>()
                .eq(ReviewReply::getReviewId, reviewId)
                .orderByAsc(ReviewReply::getCreateTime));
        return toReplyVO(replies);
    }

    @Transactional
    public void deleteReply(Long replyId) {
        ReviewReply reply = reviewReplyMapper.selectById(replyId);
        if (reply == null) {
            throw new BizException(404, "回复不存在");
        }
        SecurityUtils.checkOwnerOrAdmin(reply.getUserId());
        // 级联清理所有下级楼中楼回复
        List<ReviewReply> allReplies = reviewReplyMapper.selectList(new LambdaQueryWrapper<ReviewReply>()
                .eq(ReviewReply::getReviewId, reply.getReviewId()));
        Map<Long, List<Long>> childrenMap = new HashMap<>();
        for (ReviewReply item : allReplies) {
            childrenMap.computeIfAbsent(item.getParentId() == null ? 0L : item.getParentId(), k -> new ArrayList<>())
                    .add(item.getId());
        }
        List<Long> toDelete = new ArrayList<>();
        Deque<Long> queue = new ArrayDeque<>();
        queue.add(replyId);
        while (!queue.isEmpty()) {
            Long curr = queue.poll();
            toDelete.add(curr);
            List<Long> children = childrenMap.get(curr);
            if (children != null) {
                queue.addAll(children);
            }
        }
        reviewReplyMapper.deleteBatchIds(toDelete);
        refreshReplyCount(reply.getReviewId());
    }

    private void refreshReplyCount(Long reviewId) {
        Long count = reviewReplyMapper.selectCount(new LambdaQueryWrapper<ReviewReply>()
                .eq(ReviewReply::getReviewId, reviewId));
        reviewMapper.update(null, new LambdaUpdateWrapper<Review>()
                .eq(Review::getId, reviewId).set(Review::getReplyCount, count == null ? 0 : count));
    }

    @Transactional
    public void featured(Long id, boolean featured) {
        Review review = require(id);
        reviewMapper.update(null, new LambdaUpdateWrapper<Review>()
                .eq(Review::getId, review.getId()).set(Review::getFeatured, featured ? 1 : 0));
    }

    @Transactional
    public void setStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException("状态取值不合法");
        }
        Review review = require(id);
        reviewMapper.update(null, new LambdaUpdateWrapper<Review>()
                .eq(Review::getId, id).set(Review::getStatus, status));
        bookService.refreshStats(review.getBookId());
    }

    public Review require(Long id) {
        Review review = reviewMapper.selectById(id);
        if (review == null) {
            throw new BizException(404, "书评不存在");
        }
        return review;
    }

    public long countAll() {
        return reviewMapper.selectCount(new LambdaQueryWrapper<Review>().eq(Review::getStatus, 1));
    }

    // ------------------------------------------------------------------ VO 装配

    private List<ReviewVO> assemble(List<Review> reviews, boolean withReplies) {
        if (reviews.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> userIds = reviews.stream().map(Review::getUserId).collect(Collectors.toSet());
        Map<Long, User> users = userService.mapByIds(userIds);
        Set<Long> bookIds = reviews.stream().map(Review::getBookId).collect(Collectors.toSet());
        Map<Long, String> bookTitles = bookMapper.selectBatchIds(bookIds).stream()
                .collect(Collectors.toMap(Book::getId, Book::getTitle, (a, b) -> a));

        List<Long> reviewIds = reviews.stream().map(Review::getId).collect(Collectors.toList());
        Long currentUser = SecurityUtils.userIdOrNull();
        Set<Long> likedIds = currentUser == null ? Set.of()
                : reviewLikeMapper.selectList(new LambdaQueryWrapper<ReviewLike>()
                        .eq(ReviewLike::getUserId, currentUser).in(ReviewLike::getReviewId, reviewIds))
                .stream().map(ReviewLike::getReviewId).collect(Collectors.toSet());

        Map<Long, List<ReviewReplyVO>> replyMap = new HashMap<>();
        if (withReplies) {
            List<ReviewReply> replies = reviewReplyMapper.selectList(new LambdaQueryWrapper<ReviewReply>()
                    .in(ReviewReply::getReviewId, reviewIds)
                    .orderByAsc(ReviewReply::getCreateTime));
            replyMap = toReplyVO(replies).stream()
                    .collect(Collectors.groupingBy(ReviewReplyVO::getReviewId));
        }

        List<ReviewVO> result = new ArrayList<>();
        for (Review review : reviews) {
            ReviewVO vo = new ReviewVO();
            BeanUtil.copyProperties(review, vo);
            User user = users.get(review.getUserId());
            vo.setNickname(displayName(user));
            vo.setAvatar(user == null ? null : user.getAvatar());
            vo.setBookTitle(bookTitles.get(review.getBookId()));
            vo.setLiked(likedIds.contains(review.getId()));
            vo.setLongReview(review.getContent() != null && review.getContent().length() >= 200);
            if (withReplies) {
                vo.setReplies(replyMap.getOrDefault(review.getId(), new ArrayList<>()));
            }
            result.add(vo);
        }
        return result;
    }

    private List<ReviewReplyVO> toReplyVO(List<ReviewReply> replies) {
        if (replies.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, User> users = userService.mapByIds(replies.stream()
                .map(ReviewReply::getUserId).collect(Collectors.toSet()));
        Map<Long, ReviewReply> byId = replies.stream()
                .collect(Collectors.toMap(ReviewReply::getId, r -> r, (a, b) -> a));
        List<ReviewReplyVO> result = new ArrayList<>();
        for (ReviewReply reply : replies) {
            ReviewReplyVO vo = new ReviewReplyVO();
            BeanUtil.copyProperties(reply, vo);
            User user = users.get(reply.getUserId());
            vo.setNickname(displayName(user));
            vo.setAvatar(user == null ? null : user.getAvatar());
            if (reply.getParentId() != null && reply.getParentId() > 0) {
                ReviewReply parent = byId.get(reply.getParentId());
                vo.setReplyToNickname(parent == null ? null
                        : displayName(users.get(parent.getUserId())));
            }
            result.add(vo);
        }
        return result;
    }

    private String displayName(User user) {
        if (user == null) {
            return "已注销用户";
        }
        return StringUtils.isBlank(user.getNickname()) ? user.getUsername() : user.getNickname();
    }
}
