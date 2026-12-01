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
        before.setPoints(50);
        User after = new User();
        after.setId(2L);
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
}
