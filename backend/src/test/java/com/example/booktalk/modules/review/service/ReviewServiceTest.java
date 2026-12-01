package com.example.booktalk.modules.review.service;

import com.example.booktalk.MybatisTestSupport;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.modules.admin.service.AdminLogService;
import com.example.booktalk.modules.book.entity.Book;
import com.example.booktalk.modules.book.mapper.BookMapper;
import com.example.booktalk.modules.book.service.BookService;
import com.example.booktalk.modules.message.service.NotificationService;
import com.example.booktalk.modules.point.service.PointService;
import com.example.booktalk.modules.review.dto.ReviewDTO;
import com.example.booktalk.modules.review.entity.Review;
import com.example.booktalk.modules.review.entity.ReviewReply;
import com.example.booktalk.modules.review.mapper.ReviewLikeMapper;
import com.example.booktalk.modules.review.mapper.ReviewMapper;
import com.example.booktalk.modules.review.mapper.ReviewReplyMapper;
import com.example.booktalk.modules.user.service.UserService;
import com.example.booktalk.security.SecurityUtils;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewMapper reviewMapper;
    @Mock
    private ReviewLikeMapper reviewLikeMapper;
    @Mock
    private ReviewReplyMapper reviewReplyMapper;
    @Mock
    private BookMapper bookMapper;
    @Mock
    private UserService userService;
    @Mock
    private BookService bookService;
    @Mock
    private PointService pointService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AdminLogService adminLogService;
    @Spy
    private ContentGuard contentGuard = new ContentGuard("");

    @InjectMocks
    private ReviewService reviewService;

    @BeforeAll
    static void initTableInfo() {
        MybatisTestSupport.init(Review.class, ReviewReply.class);
    }

    @Test
    void saveRejectsUpdatingHiddenReview() {
        Book book = new Book();
        book.setId(1L);
        book.setStatus(1);
        when(bookService.requireBook(1L)).thenReturn(book);

        Review hidden = new Review();
        hidden.setId(20L);
        hidden.setUserId(2L);
        hidden.setBookId(1L);
        hidden.setStatus(0);
        when(reviewMapper.selectOne(any())).thenReturn(hidden);

        ReviewDTO dto = new ReviewDTO();
        dto.setBookId(1L);
        dto.setScore(5);
        dto.setContent("修改一条已经被隐藏的书评内容");

        try (MockedStatic<SecurityUtils> sec = Mockito.mockStatic(SecurityUtils.class)) {
            sec.when(SecurityUtils::userId).thenReturn(2L);
            assertThatThrownBy(() -> reviewService.save(dto))
                    .isInstanceOf(BizException.class)
                    .hasMessageContaining("隐藏");
        }
    }

    @Test
    void deleteReplyCascadesChildReplies() {
        ReviewReply root = new ReviewReply();
        root.setId(1L);
        root.setReviewId(50L);
        root.setParentId(0L);
        root.setUserId(2L);

        ReviewReply child = new ReviewReply();
        child.setId(2L);
        child.setReviewId(50L);
        child.setParentId(1L);
        child.setUserId(3L);

        when(reviewReplyMapper.selectById(1L)).thenReturn(root);
        when(reviewReplyMapper.selectList(any())).thenReturn(List.of(root, child));
        when(reviewReplyMapper.selectCount(any())).thenReturn(0L);

        try (MockedStatic<SecurityUtils> sec = Mockito.mockStatic(SecurityUtils.class)) {
            reviewService.deleteReply(1L);
        }

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Long>> captor = ArgumentCaptor.forClass(List.class);
        verify(reviewReplyMapper).deleteBatchIds(captor.capture());
        assertThat(captor.getValue()).containsExactlyInAnyOrder(1L, 2L);
    }
}
