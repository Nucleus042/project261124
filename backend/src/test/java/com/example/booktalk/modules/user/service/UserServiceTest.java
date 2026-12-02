package com.example.booktalk.modules.user.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.example.booktalk.MybatisTestSupport;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.modules.user.dto.LoginDTO;
import com.example.booktalk.modules.user.dto.ProfileDTO;
import com.example.booktalk.modules.user.dto.RegisterDTO;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.mapper.UserMapper;
import com.example.booktalk.modules.user.vo.UserVO;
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

    @BeforeAll
    static void initTableInfo() {
        MybatisTestSupport.init(User.class);
    }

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
        user.setRole("user");
        user.setStatus(1);
        when(userMapper.selectById(9L)).thenReturn(user);

        try (MockedStatic<StpUtil> stp = Mockito.mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(true);
            stp.when(StpUtil::getLoginIdAsLong).thenReturn(1L);
            userService.updateStatus(9L, 0);
            stp.verify(() -> StpUtil.kickout(9L));
        }
    }

    @Test
    void adminCannotDisableAnotherAdminOrSuperAdmin() {
        User otherAdmin = new User();
        otherAdmin.setId(5L);
        otherAdmin.setRole("admin");
        otherAdmin.setStatus(1);
        when(userMapper.selectById(5L)).thenReturn(otherAdmin);

        User superAdmin = new User();
        superAdmin.setId(1L);
        superAdmin.setRole("super_admin");
        superAdmin.setStatus(1);
        when(userMapper.selectById(1L)).thenReturn(superAdmin);

        try (MockedStatic<StpUtil> stp = Mockito.mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(true);
            stp.when(StpUtil::getLoginIdAsLong).thenReturn(2L);
            stp.when(() -> StpUtil.hasRole("super_admin")).thenReturn(false);

            assertThatThrownBy(() -> userService.updateStatus(5L, 0))
                    .isInstanceOf(BizException.class)
                    .hasMessageContaining("无权操作其他管理员");

            stp.when(() -> StpUtil.hasRole("super_admin")).thenReturn(true);
            assertThatThrownBy(() -> userService.updateStatus(1L, 0))
                    .isInstanceOf(BizException.class)
                    .hasMessageContaining("超级管理员");
        }
    }

    @Test
    void onlySuperAdminCanChangeRole() {
        User normalUser = new User();
        normalUser.setId(3L);
        normalUser.setRole("user");

        try (MockedStatic<StpUtil> stp = Mockito.mockStatic(StpUtil.class)) {
            stp.when(StpUtil::isLogin).thenReturn(true);
            stp.when(StpUtil::getLoginIdAsLong).thenReturn(2L);
            stp.when(() -> StpUtil.hasRole("super_admin")).thenReturn(false);

            assertThatThrownBy(() -> userService.updateRole(3L, "admin"))
                    .isInstanceOf(BizException.class)
                    .hasMessageContaining("仅超级管理员");

            stp.when(() -> StpUtil.hasRole("super_admin")).thenReturn(true);
            when(userMapper.selectById(3L)).thenReturn(normalUser);
            userService.updateRole(3L, "admin");
            verify(userMapper).updateById(any(User.class));
        }
    }

    @Test
    void updateProfileRejectsBlankNicknameAndNoOpChanges() {
        User current = new User();
        current.setId(2L);
        current.setUsername("alice");
        current.setNickname("爱丽丝");
        current.setEmail("alice@novel.local");
        current.setBio("书虫");
        when(userMapper.selectById(2L)).thenReturn(current);

        try (MockedStatic<StpUtil> stp = Mockito.mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getLoginIdAsLong).thenReturn(2L);

            ProfileDTO blankDto = new ProfileDTO();
            blankDto.setNickname("   ");
            assertThatThrownBy(() -> userService.updateProfile(blankDto))
                    .isInstanceOf(BizException.class)
                    .hasMessageContaining("昵称不能为空");

            ProfileDTO sameDto = new ProfileDTO();
            sameDto.setNickname("爱丽丝");
            sameDto.setEmail("alice@novel.local");
            sameDto.setBio("书虫");
            assertThatThrownBy(() -> userService.updateProfile(sameDto))
                    .isInstanceOf(BizException.class)
                    .hasMessageContaining("资料未发生变化");
        }
    }
}
