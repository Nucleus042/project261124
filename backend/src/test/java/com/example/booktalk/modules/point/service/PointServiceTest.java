package com.example.booktalk.modules.point.service;

import com.example.booktalk.MybatisTestSupport;
import com.example.booktalk.modules.point.entity.PointLog;
import com.example.booktalk.modules.point.mapper.PointLogMapper;
import com.example.booktalk.modules.point.vo.LevelInfo;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.mapper.UserMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PointServiceTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private PointLogMapper pointLogMapper;

    @InjectMocks
    private PointService pointService;

    @BeforeAll
    static void initTableInfo() {
        MybatisTestSupport.init(User.class, PointLog.class);
    }

    @Test
    void levelInfoMatchesBoundaries() {
        assertThat(LevelInfo.fromPoints(0).getLevel()).isEqualTo(1);
        assertThat(LevelInfo.fromPoints(100).getLevel()).isEqualTo(2);
        assertThat(LevelInfo.fromPoints(320).getLevelName()).isEqualTo("书海泛舟");
        assertThat(LevelInfo.fromPoints(3500).getNextLevelPoints()).isNull();
    }

    @Test
    void awardDeduplicatesByReferenceAndEnforcesDailyLimit() {
        User user = new User();
        user.setId(2L);
        user.setPoints(100);
        when(userMapper.selectById(2L)).thenReturn(user);

        when(pointLogMapper.selectCount(any())).thenReturn(1L);
        boolean dup = pointService.award(2L, "review", 10, "review", 5L, "重复", true, 0);
        assertThat(dup).isFalse();
        verify(pointLogMapper, never()).insert(any(PointLog.class));

        when(pointLogMapper.selectCount(any())).thenReturn(3L);
        boolean capped = pointService.award(2L, "booklist", 15, "book_list", 9L, "上限", false, 3);
        assertThat(capped).isFalse();
    }

    @Test
    void awardUpdatesUserAndInsertsLog() {
        User before = new User();
        before.setId(2L);
        before.setRole("user");
        before.setPoints(50);
        User after = new User();
        after.setId(2L);
        after.setRole("user");
        after.setPoints(60);
        when(userMapper.selectById(2L)).thenReturn(before, after);
        when(pointLogMapper.selectCount(any())).thenReturn(0L);

        boolean ok = pointService.award(2L, "review", 10, "review", 12L, "发表书评", true, 0);
        assertThat(ok).isTrue();
        verify(userMapper).update(eq(null), any());

        ArgumentCaptor<PointLog> captor = ArgumentCaptor.forClass(PointLog.class);
        verify(pointLogMapper).insert(captor.capture());
        assertThat(captor.getValue().getDelta()).isEqualTo(10);
        assertThat(captor.getValue().getBalance()).isEqualTo(60);
    }

    @Test
    void awardEnforcesCapForNormalUsersButNotAdmins() {
        User cappedUser = new User();
        cappedUser.setId(2L);
        cappedUser.setRole("user");
        cappedUser.setPoints(3000);
        when(userMapper.selectById(2L)).thenReturn(cappedUser);
        when(pointLogMapper.selectCount(any())).thenReturn(0L);

        boolean capped = pointService.award(2L, "post", 10, "post", 1L, "发帖", false, 5);
        assertThat(capped).isFalse();
        verify(pointLogMapper, never()).insert(any(PointLog.class));

        User nearCap = new User();
        nearCap.setId(3L);
        nearCap.setRole("user");
        nearCap.setPoints(2995);
        User afterCap = new User();
        afterCap.setId(3L);
        afterCap.setRole("user");
        afterCap.setPoints(3000);
        when(userMapper.selectById(3L)).thenReturn(nearCap, afterCap);

        boolean clamped = pointService.award(3L, "post", 10, "post", 2L, "发帖", false, 5);
        assertThat(clamped).isTrue();
        ArgumentCaptor<PointLog> captor = ArgumentCaptor.forClass(PointLog.class);
        verify(pointLogMapper).insert(captor.capture());
        assertThat(captor.getValue().getDelta()).isEqualTo(5);
        assertThat(captor.getValue().getBalance()).isEqualTo(3000);

        User admin = new User();
        admin.setId(1L);
        admin.setRole("super_admin");
        admin.setPoints(9999);
        User adminAfter = new User();
        adminAfter.setId(1L);
        adminAfter.setRole("super_admin");
        adminAfter.setPoints(10009);
        when(userMapper.selectById(1L)).thenReturn(admin, adminAfter);

        boolean adminAwarded = pointService.award(1L, "post", 10, "post", 3L, "发帖", false, 5);
        assertThat(adminAwarded).isTrue();
    }

    @Test
    void deductClampsAtZeroAndLogsNegativeDelta() {
        User user = new User();
        user.setId(4L);
        user.setRole("user");
        user.setPoints(6);
        User after = new User();
        after.setId(4L);
        after.setRole("user");
        after.setPoints(0);
        when(userMapper.selectById(4L)).thenReturn(user, after);

        int deducted = pointService.deduct(4L, "report_penalty", 10, "review", 9L, "违规扣分");
        assertThat(deducted).isEqualTo(6);

        ArgumentCaptor<PointLog> captor = ArgumentCaptor.forClass(PointLog.class);
        verify(pointLogMapper).insert(captor.capture());
        assertThat(captor.getValue().getDelta()).isEqualTo(-6);
        assertThat(captor.getValue().getBalance()).isEqualTo(0);
    }
}
