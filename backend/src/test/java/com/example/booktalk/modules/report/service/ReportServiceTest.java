package com.example.booktalk.modules.report.service;

import com.example.booktalk.MybatisTestSupport;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.modules.admin.service.AdminLogService;
import com.example.booktalk.modules.booklist.mapper.BookListMapper;
import com.example.booktalk.modules.booklist.service.BookListService;
import com.example.booktalk.modules.forum.mapper.PostMapper;
import com.example.booktalk.modules.forum.service.ForumService;
import com.example.booktalk.modules.message.service.NotificationService;
import com.example.booktalk.modules.point.service.PointService;
import com.example.booktalk.modules.report.dto.ReportHandleDTO;
import com.example.booktalk.modules.report.entity.Report;
import com.example.booktalk.modules.report.mapper.ReportMapper;
import com.example.booktalk.modules.review.entity.Review;
import com.example.booktalk.modules.review.mapper.ReviewMapper;
import com.example.booktalk.modules.review.service.ReviewService;
import com.example.booktalk.modules.user.service.UserService;
import com.example.booktalk.security.SecurityUtils;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private ReportMapper reportMapper;
    @Mock
    private ReviewMapper reviewMapper;
    @Mock
    private PostMapper postMapper;
    @Mock
    private BookListMapper bookListMapper;
    @Mock
    private UserService userService;
    @Mock
    private ReviewService reviewService;
    @Mock
    private ForumService forumService;
    @Mock
    private BookListService bookListService;
    @Mock
    private AdminLogService adminLogService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private PointService pointService;
    @Spy
    private ContentGuard contentGuard = new ContentGuard("");

    @InjectMocks
    private ReportService reportService;

    @BeforeAll
    static void initTableInfo() {
        MybatisTestSupport.init(Report.class);
    }

    @Test
    void handleSucceedsWhenReportedTargetAlreadyDeleted() {
        Report report = new Report();
        report.setId(5L);
        report.setTargetType("review");
        report.setTargetId(88L);
        report.setStatus(0);

        when(reportMapper.selectById(5L)).thenReturn(report);
        when(reviewMapper.selectById(88L)).thenReturn(null);

        ReportHandleDTO dto = new ReportHandleDTO();
        dto.setStatus(1);
        dto.setDeleteContent(true);

        try (MockedStatic<SecurityUtils> sec = Mockito.mockStatic(SecurityUtils.class)) {
            sec.when(SecurityUtils::userId).thenReturn(1L);
            reportService.handle(5L, dto);
        }

        verify(reviewService, never()).delete(any());
        verify(reportMapper).update(eq(null), any());
        verify(adminLogService).log(eq("report"), eq("处理举报（成立）"), eq("review"), eq(88L), any());
    }

    @Test
    void handleDeletesContentAndDeductsPointsByDefault() {
        Report report = new Report();
        report.setId(6L);
        report.setReporterId(2L);
        report.setTargetType("review");
        report.setTargetId(99L);
        report.setStatus(0);

        Review target = new Review();
        target.setId(99L);
        target.setUserId(4L);

        when(reportMapper.selectById(6L)).thenReturn(report);
        when(reviewMapper.selectById(99L)).thenReturn(target);
        when(pointService.deduct(eq(4L), eq("report_penalty"), eq(10), eq("review"), eq(99L), anyString()))
                .thenReturn(10);

        ReportHandleDTO dto = new ReportHandleDTO();
        dto.setStatus(1);

        try (MockedStatic<SecurityUtils> sec = Mockito.mockStatic(SecurityUtils.class)) {
            sec.when(SecurityUtils::userId).thenReturn(1L);
            reportService.handle(6L, dto);
        }

        verify(reviewService).delete(99L);
        verify(pointService).deduct(eq(4L), eq("report_penalty"), eq(10), eq("review"), eq(99L), anyString());
        verify(notificationService).send(eq(4L), eq(1L), eq("report"), eq("内容违规处置通知"), anyString(), eq("report"), eq(6L));
    }
}
