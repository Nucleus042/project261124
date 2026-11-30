package com.example.booktalk.modules.user.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.modules.user.dto.LoginDTO;
import com.example.booktalk.modules.user.dto.RegisterDTO;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.mapper.UserMapper;
import com.example.booktalk.modules.user.vo.UserVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserMapper userMapper;
    @Spy
    private ContentGuard contentGuard = new ContentGuard("");

    @InjectMocks
    private UserService userService;

    @Test
    void registerNormalizesBlankEmailToNull() {
        when(userMapper.selectCount(any())).thenReturn(0L);

        RegisterDTO dto = new RegisterDTO();
        dto.setUsername("reader01");
        dto.setPassword("secret123");
        dto.setEmail("   ");

        UserVO vo = userService.register(dto);
        assertThat(vo.getUsername()).isEqualTo("reader01");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(captor.capture());
        assertThat(captor.getValue().getEmail()).isNull();
        assertThat(BCrypt.checkpw("secret123", captor.getValue().getPassword())).isTrue();
    }

    @Test
    void loginRejectsDisabledAccount() {
        User disabled = new User();
        disabled.setId(9L);
        disabled.setUsername("bob");
        disabled.setPassword(BCrypt.hashpw("123456"));
        disabled.setStatus(0);
        when(userMapper.selectOne(any())).thenReturn(disabled);

        LoginDTO dto = new LoginDTO();
        dto.setUsername("bob");
        dto.setPassword("123456");

        assertThatThrownBy(() -> userService.login(dto))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("禁用");
    }

    @Test
    void updateStatusKicksOutDisabledUser() {
        User user = new User();
        user.setId(9L);
        user.setStatus(1);
        when(userMapper.selectById(9L)).thenReturn(user);

        try (MockedStatic<StpUtil> stp = Mockito.mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getLoginIdAsLong).thenReturn(1L);
            userService.updateStatus(9L, 0);
            stp.verify(() -> StpUtil.kickout(9L));
        }
    }
}
