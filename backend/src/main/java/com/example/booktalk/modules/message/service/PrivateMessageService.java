package com.example.booktalk.modules.message.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.modules.message.dto.PrivateMessageDTO;
import com.example.booktalk.modules.message.entity.PrivateMessage;
import com.example.booktalk.modules.message.mapper.PrivateMessageMapper;
import com.example.booktalk.modules.message.vo.ConversationVO;
import com.example.booktalk.modules.message.vo.PrivateMessageVO;
import com.example.booktalk.modules.point.vo.LevelInfo;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.service.UserService;
import com.example.booktalk.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class PrivateMessageService {

    private final PrivateMessageMapper messageMapper;
    private final UserService userService;
    private final ContentGuard contentGuard;

    public PrivateMessageService(PrivateMessageMapper messageMapper, UserService userService,
                                 ContentGuard contentGuard) {
        this.messageMapper = messageMapper;
        this.userService = userService;
        this.contentGuard = contentGuard;
    }

    @Transactional
    public PrivateMessageVO send(PrivateMessageDTO dto) {
        Long senderId = SecurityUtils.userId();
        if (Objects.equals(senderId, dto.getReceiverId())) {
            throw new BizException("不能给自己发送私信");
        }
        User receiver = userService.require(dto.getReceiverId());
        if (receiver.getStatus() != null && receiver.getStatus() == 0) {
            throw new BizException("对方账号已被禁用，无法发送私信");
        }
        String content = dto.getContent().trim();
        if (content.isEmpty()) {
            throw new BizException("私信内容不能为空");
        }
        contentGuard.checkSensitive(content);

        PrivateMessage pm = new PrivateMessage();
        pm.setSenderId(senderId);
        pm.setReceiverId(dto.getReceiverId());
        pm.setContent(content);
        pm.setIsRead(0);
        pm.setCreateTime(LocalDateTime.now());
        messageMapper.insert(pm);

        User sender = userService.findById(senderId);
        return toVO(pm, sender, senderId);
    }

    public List<ConversationVO> conversations() {
        Long me = SecurityUtils.userId();
        List<PrivateMessage> all = messageMapper.selectList(new LambdaQueryWrapper<PrivateMessage>()
                .and(w -> w.eq(PrivateMessage::getSenderId, me).or().eq(PrivateMessage::getReceiverId, me))
                .orderByDesc(PrivateMessage::getId));
        if (all.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, ConversationVO> grouped = new LinkedHashMap<>();
        for (PrivateMessage pm : all) {
            Long peerId = Objects.equals(pm.getSenderId(), me) ? pm.getReceiverId() : pm.getSenderId();
            ConversationVO conv = grouped.get(peerId);
            if (conv == null) {
                conv = new ConversationVO();
                conv.setPeerId(peerId);
                conv.setLastMessage(pm.getContent());
                conv.setLastTime(pm.getCreateTime());
                conv.setUnreadCount(0L);
                grouped.put(peerId, conv);
            }
            if (Objects.equals(pm.getReceiverId(), me) && (pm.getIsRead() == null || pm.getIsRead() == 0)) {
                conv.setUnreadCount(conv.getUnreadCount() + 1);
            }
        }
        Set<Long> peerIds = grouped.keySet();
        Map<Long, User> peers = userService.mapByIds(peerIds);
        for (ConversationVO conv : grouped.values()) {
            User peer = peers.get(conv.getPeerId());
            conv.setPeerNickname(displayName(peer));
            conv.setPeerAvatar(peer == null ? null : peer.getAvatar());
            LevelInfo levelInfo = LevelInfo.fromPoints(peer == null ? 0 : peer.getPoints());
            conv.setPeerLevel(levelInfo.getLevel());
            conv.setPeerLevelName(levelInfo.getLevelName());
        }
        return new ArrayList<>(grouped.values());
    }

    @Transactional
    public PageResult<PrivateMessageVO> messages(Long peerId, PageQuery query) {
        Long me = SecurityUtils.userId();
        if (Objects.equals(me, peerId)) {
            throw new BizException("不能与自己发起对话");
        }
        User peer = userService.require(peerId);
        markConversationRead(peerId);

        LambdaQueryWrapper<PrivateMessage> wrapper = new LambdaQueryWrapper<PrivateMessage>()
                .and(w -> w
                        .and(a -> a.eq(PrivateMessage::getSenderId, me).eq(PrivateMessage::getReceiverId, peerId))
                        .or(b -> b.eq(PrivateMessage::getSenderId, peerId).eq(PrivateMessage::getReceiverId, me)))
                .orderByDesc(PrivateMessage::getId);
        Page<PrivateMessage> page = messageMapper.selectPage(
                new Page<>(query.getCurrent(), query.getSize()), wrapper);

        User meUser = userService.findById(me);
        Map<Long, User> userMap = new LinkedHashMap<>();
        if (meUser != null) {
            userMap.put(me, meUser);
        }
        userMap.put(peerId, peer);

        List<PrivateMessage> reversed = new ArrayList<>(page.getRecords());
        java.util.Collections.reverse(reversed);
        List<PrivateMessageVO> vos = new ArrayList<>();
        for (PrivateMessage pm : reversed) {
            vos.add(toVO(pm, userMap.get(pm.getSenderId()), me));
        }
        return PageResult.of(vos, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Transactional
    public void markConversationRead(Long peerId) {
        Long me = SecurityUtils.userId();
        messageMapper.update(null, new LambdaUpdateWrapper<PrivateMessage>()
                .eq(PrivateMessage::getSenderId, peerId)
                .eq(PrivateMessage::getReceiverId, me)
                .eq(PrivateMessage::getIsRead, 0)
                .set(PrivateMessage::getIsRead, 1));
    }

    public long unreadCount(Long userId) {
        if (userId == null) {
            return 0;
        }
        Long count = messageMapper.selectCount(new LambdaQueryWrapper<PrivateMessage>()
                .eq(PrivateMessage::getReceiverId, userId)
                .eq(PrivateMessage::getIsRead, 0));
        return count == null ? 0 : count;
    }

    private PrivateMessageVO toVO(PrivateMessage pm, User sender, Long me) {
        PrivateMessageVO vo = new PrivateMessageVO();
        vo.setId(pm.getId());
        vo.setSenderId(pm.getSenderId());
        vo.setReceiverId(pm.getReceiverId());
        vo.setContent(pm.getContent());
        vo.setIsRead(pm.getIsRead());
        vo.setCreateTime(pm.getCreateTime());
        vo.setSenderNickname(displayName(sender));
        vo.setSenderAvatar(sender == null ? null : sender.getAvatar());
        vo.setMine(Objects.equals(pm.getSenderId(), me));
        return vo;
    }

    private String displayName(User user) {
        if (user == null) {
            return "已注销用户";
        }
        return StringUtils.isBlank(user.getNickname()) ? user.getUsername() : user.getNickname();
    }
}
