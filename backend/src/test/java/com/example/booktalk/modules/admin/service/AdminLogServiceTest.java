package com.example.booktalk.modules.admin.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.booktalk.MybatisTestSupport;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.modules.admin.entity.OperationLog;
import com.example.booktalk.modules.admin.mapper.OperationLogMapper;
import com.example.booktalk.modules.admin.vo.OperationLogVO;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.service.UserService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminLogServiceTest {

    @Mock
    private OperationLogMapper operationLogMapper;
    @Mock
    private UserService userService;

    @InjectMocks
    private AdminLogService adminLogService;

    @BeforeAll
    static void initTableInfo() {
        MybatisTestSupport.init(OperationLog.class);
    }

    @Test
    void pageAssemblesAdminInfo() {
        OperationLog log = new OperationLog();
        log.setId(1L);
        log.setAdminId(1L);
        log.setModule("recommend");
        log.setAction("通过书籍推荐");
        log.setTargetType("recommend");
        log.setTargetId(10L);
        log.setDetail("《球状闪电》");
        log.setCreateTime(LocalDateTime.now());

        Page<OperationLog> mpPage = new Page<>(1, 10, 1);
        mpPage.setRecords(List.of(log));
        when(operationLogMapper.selectPage(any(), any())).thenReturn(mpPage);

        User admin = new User();
        admin.setId(1L);
        admin.setUsername("admin");
        admin.setNickname("平台管理员");
        when(userService.mapByIds(any())).thenReturn(Map.of(1L, admin));

        PageResult<OperationLogVO> res = adminLogService.page(new PageQuery(), "recommend", null);
        assertThat(res.getTotal()).isEqualTo(1L);
        assertThat(res.getRecords()).hasSize(1);
        assertThat(res.getRecords().get(0).getAdminNickname()).isEqualTo("平台管理员");
        assertThat(res.getRecords().get(0).getAdminUsername()).isEqualTo("admin");
    }

    @Test
    void pageFiltersByAdminAccountAndReturnsEmptyWhenNoUserMatches() {
        when(userService.findIdsByAccount("nonexistent")).thenReturn(List.of());
        PageResult<OperationLogVO> empty = adminLogService.page(new PageQuery(), null, null, "nonexistent");
        assertThat(empty.getTotal()).isZero();
        assertThat(empty.getRecords()).isEmpty();
        verify(operationLogMapper, never()).selectPage(any(), any());

        when(userService.findIdsByAccount("admin")).thenReturn(List.of(1L));
        Page<OperationLog> mpPage = new Page<>(1, 10, 0);
        mpPage.setRecords(List.of());
        when(operationLogMapper.selectPage(any(), any())).thenReturn(mpPage);

        PageResult<OperationLogVO> res = adminLogService.page(new PageQuery(), null, null, "admin");
        assertThat(res.getTotal()).isZero();
    }
}
