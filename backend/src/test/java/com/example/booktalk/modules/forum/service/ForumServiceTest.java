package com.example.booktalk.modules.forum.service;

import com.example.booktalk.MybatisTestSupport;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.modules.admin.service.AdminLogService;
import com.example.booktalk.modules.forum.entity.Post;
import com.example.booktalk.modules.forum.entity.Reply;
import com.example.booktalk.modules.forum.mapper.ForumBoardMapper;
import com.example.booktalk.modules.forum.mapper.PostLikeMapper;
import com.example.booktalk.modules.forum.mapper.PostMapper;
import com.example.booktalk.modules.forum.mapper.ReplyMapper;
import com.example.booktalk.modules.message.service.NotificationService;
import com.example.booktalk.modules.point.service.PointService;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ForumServiceTest {

    @Mock
    private ForumBoardMapper boardMapper;
    @Mock
    private PostMapper postMapper;
    @Mock
    private ReplyMapper replyMapper;
    @Mock
    private PostLikeMapper postLikeMapper;
    @Mock
    private UserService userService;
    @Mock
    private PointService pointService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AdminLogService adminLogService;
    @Spy
    private ContentGuard contentGuard = new ContentGuard("");

    @InjectMocks
    private ForumService forumService;

    @BeforeAll
    static void initTableInfo() {
        MybatisTestSupport.init(Post.class, Reply.class);
    }

    @Test
    void deleteReplyCascadesChildReplies() {
        Reply root = reply(10L, 100L, 0L, 5L);
        Reply child = reply(11L, 100L, 10L, 6L);
        Reply grandChild = reply(12L, 100L, 11L, 7L);
        Reply unrelated = reply(13L, 100L, 0L, 8L);

        when(replyMapper.selectById(10L)).thenReturn(root);
        when(replyMapper.selectList(any())).thenReturn(List.of(root, child, grandChild, unrelated));
        when(replyMapper.selectCount(any())).thenReturn(1L);

        try (MockedStatic<SecurityUtils> sec = Mockito.mockStatic(SecurityUtils.class)) {
            forumService.deleteReply(10L);
        }

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Long>> captor = ArgumentCaptor.forClass(List.class);
        verify(replyMapper).deleteBatchIds(captor.capture());
        assertThat(captor.getValue()).containsExactlyInAnyOrder(10L, 11L, 12L);
    }

    private Reply reply(Long id, Long postId, Long parentId, Long userId) {
        Reply r = new Reply();
        r.setId(id);
        r.setPostId(postId);
        r.setParentId(parentId);
        r.setUserId(userId);
        return r;
    }
}
