package com.example.booktalk.modules.message.service;

import com.example.booktalk.MybatisTestSupport;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.modules.message.dto.PrivateMessageDTO;
import com.example.booktalk.modules.message.entity.PrivateMessage;
import com.example.booktalk.modules.message.mapper.PrivateMessageMapper;
import com.example.booktalk.modules.message.vo.PrivateMessageVO;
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
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PrivateMessageServiceTest {

    @Mock
    private PrivateMessageMapper messageMapper;
    @Mock
    private UserService userService;
    @Spy
    private ContentGuard contentGuard = new ContentGuard("");

    @InjectMocks
    private PrivateMessageService privateMessageService;

    @BeforeAll
    static void initTableInfo() {
        MybatisTestSupport.init(PrivateMessage.class);
    }

    @Test
    void sendRejectsSelfAndDisabledReceiver() {
        PrivateMessageDTO dto = new PrivateMessageDTO();
        dto.setReceiverId(2L);
        dto.setContent("你好");

        try (MockedStatic<SecurityUtils> sec = Mockito.mockStatic(SecurityUtils.class)) {
            sec.when(SecurityUtils::userId).thenReturn(2L);
            assertThatThrownBy(() -> privateMessageService.send(dto))
                    .isInstanceOf(BizException.class)
                    .hasMessageContaining("自己");
        }

        User disabled = new User();
        disabled.setId(3L);
        disabled.setStatus(0);
        when(userService.require(3L)).thenReturn(disabled);
        dto.setReceiverId(3L);

        try (MockedStatic<SecurityUtils> sec = Mockito.mockStatic(SecurityUtils.class)) {
            sec.when(SecurityUtils::userId).thenReturn(2L);
            assertThatThrownBy(() -> privateMessageService.send(dto))
                    .isInstanceOf(BizException.class)
                    .hasMessageContaining("禁用");
        }
    }

    @Test
    void sendSucceedsAndReturnsMineVO() {
        User receiver = new User();
        receiver.setId(3L);
        receiver.setStatus(1);
        User sender = new User();
        sender.setId(2L);
        sender.setNickname("爱丽丝");
        when(userService.require(3L)).thenReturn(receiver);
        when(userService.findById(2L)).thenReturn(sender);

        PrivateMessageDTO dto = new PrivateMessageDTO();
        dto.setReceiverId(3L);
        dto.setContent("书单推荐得很好！");

        try (MockedStatic<SecurityUtils> sec = Mockito.mockStatic(SecurityUtils.class)) {
            sec.when(SecurityUtils::userId).thenReturn(2L);
            PrivateMessageVO vo = privateMessageService.send(dto);
            assertThat(vo.isMine()).isTrue();
            assertThat(vo.getSenderNickname()).isEqualTo("爱丽丝");
            verify(messageMapper).insert(any(PrivateMessage.class));
        }
    }
}
