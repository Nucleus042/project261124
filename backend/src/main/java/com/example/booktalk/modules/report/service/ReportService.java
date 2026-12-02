package com.example.booktalk.modules.report.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.modules.admin.service.AdminLogService;
import com.example.booktalk.modules.booklist.entity.BookList;
import com.example.booktalk.modules.booklist.mapper.BookListMapper;
import com.example.booktalk.modules.booklist.service.BookListService;
import com.example.booktalk.modules.forum.entity.Post;
import com.example.booktalk.modules.forum.mapper.PostMapper;
import com.example.booktalk.modules.forum.service.ForumService;
import com.example.booktalk.modules.message.service.NotificationService;
import com.example.booktalk.modules.point.service.PointService;
import com.example.booktalk.modules.report.dto.ReportDTO;
import com.example.booktalk.modules.report.dto.ReportHandleDTO;
import com.example.booktalk.modules.report.entity.Report;
import com.example.booktalk.modules.report.mapper.ReportMapper;
import com.example.booktalk.modules.report.vo.ReportVO;
import com.example.booktalk.modules.review.entity.Review;
import com.example.booktalk.modules.review.mapper.ReviewMapper;
import com.example.booktalk.modules.review.service.ReviewService;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.service.UserService;
import com.example.booktalk.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private final ReportMapper reportMapper;
    private final ReviewMapper reviewMapper;
    private final PostMapper postMapper;
    private final BookListMapper bookListMapper;
    private final UserService userService;
    private final ReviewService reviewService;
    private final ForumService forumService;
    private final BookListService bookListService;
    private final AdminLogService adminLogService;
    private final ContentGuard contentGuard;
    private final NotificationService notificationService;
    private final PointService pointService;

    public ReportService(ReportMapper reportMapper, ReviewMapper reviewMapper, PostMapper postMapper,
                         BookListMapper bookListMapper, UserService userService,
                         ReviewService reviewService, ForumService forumService,
                         BookListService bookListService, AdminLogService adminLogService,
                         ContentGuard contentGuard, NotificationService notificationService,
                         PointService pointService) {
        this.reportMapper = reportMapper;
        this.reviewMapper = reviewMapper;
        this.postMapper = postMapper;
        this.bookListMapper = bookListMapper;
        this.userService = userService;
        this.reviewService = reviewService;
        this.forumService = forumService;
        this.bookListService = bookListService;
        this.adminLogService = adminLogService;
        this.contentGuard = contentGuard;
        this.notificationService = notificationService;
        this.pointService = pointService;
    }

    @Transactional
    public Long create(ReportDTO dto) {
        Long userId = SecurityUtils.userId();
        contentGuard.checkSensitive(dto.getReason());
        Long ownerId = targetOwner(dto.getTargetType(), dto.getTargetId());
        if (ownerId == null) {
            throw new BizException(404, "举报对象不存在或已下架");
        }
        if (Objects.equals(ownerId, userId)) {
            throw new BizException("不能举报自己发布的内容");
        }
        Long duplicated = reportMapper.selectCount(new LambdaQueryWrapper<Report>()
                .eq(Report::getReporterId, userId)
                .eq(Report::getTargetType, dto.getTargetType())
                .eq(Report::getTargetId, dto.getTargetId())
                .eq(Report::getStatus, 0));
        if (duplicated != null && duplicated > 0) {
            throw new BizException("你已举报过该内容，请等待管理员处理");
        }
        Report report = new Report();
        report.setReporterId(userId);
        report.setTargetType(dto.getTargetType());
        report.setTargetId(dto.getTargetId());
        report.setReason(dto.getReason().trim());
        report.setStatus(0);
        reportMapper.insert(report);
        return report.getId();
    }

    private Long targetOwner(String type, Long targetId) {
        switch (type) {
            case "review" -> {
                Review review = reviewMapper.selectById(targetId);
                if (review == null || (review.getStatus() != null && review.getStatus() == 0)) {
                    return null;
                }
                return review.getUserId();
            }
            case "post" -> {
                Post post = postMapper.selectById(targetId);
                if (post == null || (post.getStatus() != null && post.getStatus() == 0)) {
                    return null;
                }
                return post.getUserId();
            }
            case "book_list" -> {
                BookList list = bookListMapper.selectById(targetId);
                if (list == null || (list.getIsPublic() != null && list.getIsPublic() == 0)) {
                    return null;
                }
                return list.getUserId();
            }
            default -> throw new BizException("举报对象类型不合法");
        }
    }

    // ------------------------------------------------------------------ 管理端

    public PageResult<ReportVO> adminPage(PageQuery query, Integer status, String targetType) {
        LambdaQueryWrapper<Report> wrapper = new LambdaQueryWrapper<Report>()
                .orderByAsc(Report::getStatus)
                .orderByDesc(Report::getCreateTime);
        if (status != null) {
            wrapper.eq(Report::getStatus, status);
        }
        if (StringUtils.isNotBlank(targetType)) {
            wrapper.eq(Report::getTargetType, targetType);
        }
        Page<Report> page = reportMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        return toPage(page);
    }

    @Transactional
    public void handle(Long id, ReportHandleDTO dto) {
        Report report = reportMapper.selectById(id);
        if (report == null) {
            throw new BizException(404, "举报记录不存在");
        }
        if (report.getStatus() != null && report.getStatus() != 0) {
            throw new BizException("该举报已处理");
        }
        Long targetOwnerId = findTargetOwnerRaw(report.getTargetType(), report.getTargetId());
        boolean alreadyDeleted = false;
        boolean shouldDelete = dto.getStatus() == 1
                && (dto.getDeleteContent() == null || Boolean.TRUE.equals(dto.getDeleteContent()));
        if (shouldDelete) {
            alreadyDeleted = deleteTargetIfExists(report.getTargetType(), report.getTargetId());
        }
        int actualDeduct = 0;
        if (dto.getStatus() == 1 && targetOwnerId != null) {
            int reqDeduct = dto.getDeductPoints() == null ? 0 : dto.getDeductPoints();
            if (reqDeduct > 0) {
                actualDeduct = pointService.deduct(
                        targetOwnerId,
                        "report_penalty",
                        reqDeduct,
                        report.getTargetType(),
                        report.getTargetId(),
                        "违规" + typeName(report.getTargetType()) + "被举报核实扣分"
                );
            }
        }

        String resultNote = StringUtils.isBlank(dto.getHandleResult()) ? null : dto.getHandleResult().trim();
        if (dto.getStatus() == 1) {
            if (StringUtils.isBlank(resultNote)) {
                List<String> parts = new ArrayList<>();
                parts.add("举报成立");
                if (alreadyDeleted) {
                    parts.add("被举报内容已提前删除");
                } else if (shouldDelete) {
                    parts.add("已删除违规" + typeName(report.getTargetType()));
                }
                if (actualDeduct > 0) {
                    parts.add("扣除积分 " + actualDeduct);
                }
                resultNote = String.join("，", parts);
            } else if (actualDeduct > 0) {
                resultNote = resultNote + "（扣分 " + actualDeduct + "）";
            }
        }
        if (resultNote != null && resultNote.length() > 255) {
            resultNote = resultNote.substring(0, 252) + "...";
        }

        reportMapper.update(null, new LambdaUpdateWrapper<Report>()
                .eq(Report::getId, id)
                .set(Report::getStatus, dto.getStatus())
                .set(Report::getHandleResult, resultNote)
                .set(Report::getHandlerId, SecurityUtils.userId())
                .set(Report::getHandleTime, LocalDateTime.now()));
        adminLogService.log("report", dto.getStatus() == 1 ? "处理举报（成立）" : "驳回举报",
                report.getTargetType(), report.getTargetId(), resultNote);
        String title = dto.getStatus() == 1 ? "举报已受理并结案" : "举报未成立（已驳回）";
        String msg = StringUtils.isNotBlank(resultNote)
                ? "处理结果：" + resultNote
                : (dto.getStatus() == 1 ? "感谢反馈，平台已依规处置相关内容" : "经核查暂不构成违规");
        notificationService.send(report.getReporterId(), SecurityUtils.userId(), "report",
                title, msg, "report", id);
        if (dto.getStatus() == 1 && targetOwnerId != null) {
            List<String> penaltyParts = new ArrayList<>();
            penaltyParts.add("你发布的" + typeName(report.getTargetType()) + "因违反社区规范被举报核实");
            if (shouldDelete && !alreadyDeleted) {
                penaltyParts.add("内容已删除");
            }
            if (actualDeduct > 0) {
                penaltyParts.add("扣除积分 " + actualDeduct);
            }
            notificationService.send(targetOwnerId, SecurityUtils.userId(), "report",
                    "内容违规处置通知", String.join("，", penaltyParts), "report", id);
        }
    }

    private Long findTargetOwnerRaw(String type, Long targetId) {
        return switch (type) {
            case "review" -> {
                Review review = reviewMapper.selectById(targetId);
                yield review == null ? null : review.getUserId();
            }
            case "post" -> {
                Post post = postMapper.selectById(targetId);
                yield post == null ? null : post.getUserId();
            }
            case "book_list" -> {
                BookList list = bookListMapper.selectById(targetId);
                yield list == null ? null : list.getUserId();
            }
            default -> null;
        };
    }

    private boolean deleteTargetIfExists(String type, Long targetId) {
        switch (type) {
            case "review" -> {
                if (reviewMapper.selectById(targetId) == null) {
                    return true;
                }
                reviewService.delete(targetId);
                return false;
            }
            case "post" -> {
                if (postMapper.selectById(targetId) == null) {
                    return true;
                }
                forumService.deletePost(targetId);
                return false;
            }
            case "book_list" -> {
                if (bookListMapper.selectById(targetId) == null) {
                    return true;
                }
                bookListService.delete(targetId);
                return false;
            }
            default -> throw new BizException("举报对象类型不合法");
        }
    }

    public long countPending() {
        return reportMapper.selectCount(new LambdaQueryWrapper<Report>().eq(Report::getStatus, 0));
    }

    // ------------------------------------------------------------------ VO（批量装配，避免 N+1）

    private PageResult<ReportVO> toPage(Page<Report> page) {
        List<Report> records = page.getRecords();
        List<ReportVO> vos = new ArrayList<>();
        if (records.isEmpty()) {
            return PageResult.of(vos, page.getTotal(), page.getCurrent(), page.getSize());
        }

        Set<Long> reviewIds = new HashSet<>();
        Set<Long> postIds = new HashSet<>();
        Set<Long> listIds = new HashSet<>();
        Set<Long> userIds = records.stream().map(Report::getReporterId).collect(Collectors.toSet());
        for (Report r : records) {
            switch (r.getTargetType()) {
                case "review" -> reviewIds.add(r.getTargetId());
                case "post" -> postIds.add(r.getTargetId());
                case "book_list" -> listIds.add(r.getTargetId());
                default -> { }
            }
        }

        Map<Long, Review> reviewMap = reviewIds.isEmpty() ? Map.of()
                : reviewMapper.selectBatchIds(reviewIds).stream()
                .collect(Collectors.toMap(Review::getId, r -> r, (a, b) -> a));
        Map<Long, Post> postMap = postIds.isEmpty() ? Map.of()
                : postMapper.selectBatchIds(postIds).stream()
                .collect(Collectors.toMap(Post::getId, p -> p, (a, b) -> a));
        Map<Long, BookList> listMap = listIds.isEmpty() ? Map.of()
                : bookListMapper.selectBatchIds(listIds).stream()
                .collect(Collectors.toMap(BookList::getId, l -> l, (a, b) -> a));

        reviewMap.values().forEach(r -> userIds.add(r.getUserId()));
        postMap.values().forEach(p -> userIds.add(p.getUserId()));
        listMap.values().forEach(l -> userIds.add(l.getUserId()));
        Map<Long, User> users = userService.mapByIds(userIds);

        for (Report report : records) {
            ReportVO vo = new ReportVO();
            vo.setId(report.getId());
            vo.setReporterId(report.getReporterId());
            vo.setTargetType(report.getTargetType());
            vo.setTargetId(report.getTargetId());
            vo.setReason(report.getReason());
            vo.setStatus(report.getStatus());
            vo.setHandleResult(report.getHandleResult());
            vo.setHandlerId(report.getHandlerId());
            vo.setHandleTime(report.getHandleTime());
            vo.setCreateTime(report.getCreateTime());
            vo.setUpdateTime(report.getUpdateTime());
            vo.setReporterName(displayName(users.get(report.getReporterId())));
            vo.setTargetTypeName(typeName(report.getTargetType()));
            fillTarget(vo, report.getTargetType(), report.getTargetId(), reviewMap, postMap, listMap, users);
            vos.add(vo);
        }
        return PageResult.of(vos, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private void fillTarget(ReportVO vo, String type, Long targetId,
                            Map<Long, Review> reviewMap, Map<Long, Post> postMap,
                            Map<Long, BookList> listMap, Map<Long, User> users) {
        if ("review".equals(type)) {
            Review review = reviewMap.get(targetId);
            if (review != null) {
                String content = review.getContent() == null ? "" : review.getContent();
                vo.setTargetTitle(content.length() > 40 ? content.substring(0, 40) + "…" : content);
                vo.setTargetContent(content);
                vo.setTargetBookId(review.getBookId());
                vo.setTargetOwnerId(review.getUserId());
                vo.setTargetOwnerName(displayName(users.get(review.getUserId())));
            } else {
                vo.setTargetTitle("（内容已删除）");
            }
        } else if ("post".equals(type)) {
            Post post = postMap.get(targetId);
            if (post != null) {
                vo.setTargetTitle(post.getTitle());
                vo.setTargetContent(post.getContent());
                vo.setTargetOwnerId(post.getUserId());
                vo.setTargetOwnerName(displayName(users.get(post.getUserId())));
            } else {
                vo.setTargetTitle("（内容已删除）");
            }
        } else if ("book_list".equals(type)) {
            BookList list = listMap.get(targetId);
            if (list != null) {
                vo.setTargetTitle(list.getTitle());
                vo.setTargetContent(list.getDescription());
                vo.setTargetOwnerId(list.getUserId());
                vo.setTargetOwnerName(displayName(users.get(list.getUserId())));
            } else {
                vo.setTargetTitle("（内容已删除）");
            }
        }
    }

    private String typeName(String type) {
        return switch (type) {
            case "review" -> "书评";
            case "post" -> "帖子";
            case "book_list" -> "书单";
            default -> type;
        };
    }

    private String displayName(User user) {
        if (user == null) {
            return "已注销用户";
        }
        return StringUtils.isBlank(user.getNickname()) ? user.getUsername() : user.getNickname();
    }
}
