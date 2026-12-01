package com.example.booktalk.modules.social.service;

import com.example.booktalk.MybatisTestSupport;
import com.example.booktalk.common.BizException;
import com.example.booktalk.modules.book.mapper.BookMapper;
import com.example.booktalk.modules.booklist.mapper.BookListItemMapper;
import com.example.booktalk.modules.booklist.mapper.BookListMapper;
import com.example.booktalk.modules.forum.mapper.PostMapper;
import com.example.booktalk.modules.message.service.NotificationService;
import com.example.booktalk.modules.review.mapper.ReviewMapper;
import com.example.booktalk.modules.social.entity.UserFollow;
import com.example.booktalk.modules.social.mapper.UserFollowMapper;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.service.UserService;
import com.example.booktalk.security.SecurityUtils;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FollowServiceTest {

    @Mock
    private UserFollowMapper followMapper;
    @Mock
    private UserService userService;
    @Mock
    private ReviewMapper reviewMapper;
    @Mock
    private BookListMapper bookListMapper;
    @Mock
    private BookListItemMapper bookListItemMapper;
    @Mock
    private PostMapper postMapper;
    @Mock
    private BookMapper bookMapper;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private FollowService followService;

    @BeforeAll
    static void initTableInfo() {
        MybatisTestSupport.init(UserFollow.class);
    }

    @Test
    void toggleFollowRejectsSelf() {
        try (MockedStatic<SecurityUtils> sec = Mockito.mockStatic(SecurityUtils.class)) {
            sec.when(SecurityUtils::userId).thenReturn(2L);
            assertThatThrownBy(() -> followService.toggleFollow(2L))
                    .isInstanceOf(BizException.class)
                    .hasMessageContaining("自己");
        }
    }

    @Test
    void toggleFollowCreatesAndNotifiesThenUnfollows() {
        User target = new User();
        target.setId(3L);
        target.setStatus(1);
        User actor = new User();
        actor.setId(2L);
        actor.setNickname("爱丽丝");

        when(userService.require(3L)).thenReturn(target);
        when(userService.findById(2L)).thenReturn(actor);
        when(followMapper.selectOne(any())).thenReturn(null);
        when(followMapper.selectCount(any())).thenReturn(1L);

        try (MockedStatic<SecurityUtils> sec = Mockito.mockStatic(SecurityUtils.class)) {
            sec.when(SecurityUtils::userId).thenReturn(2L);
            Map<String, Object> res = followService.toggleFollow(3L);
            assertThat(res.get("followed")).isEqualTo(true);
            verify(followMapper).insert(any(UserFollow.class));
            verify(notificationService).send(eq(3L), eq(2L), eq("follow"), any(), any(), eq("user"), eq(2L));
        }

        UserFollow existing = new UserFollow();
        existing.setId(9L);
        when(followMapper.selectOne(any())).thenReturn(existing);
        when(followMapper.selectCount(any())).thenReturn(0L);

        try (MockedStatic<SecurityUtils> sec = Mockito.mockStatic(SecurityUtils.class)) {
            sec.when(SecurityUtils::userId).thenReturn(2L);
            Map<String, Object> res = followService.toggleFollow(3L);
            assertThat(res.get("followed")).isEqualTo(false);
            verify(followMapper).deleteById(9L);
        }
    }
}
