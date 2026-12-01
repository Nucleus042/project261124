package com.example.booktalk.modules.message.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.modules.message.entity.Notification;
import com.example.booktalk.modules.message.mapper.NotificationMapper;
import com.example.booktalk.modules.message.vo.NotificationVO;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.service.UserService;
import com.example.booktalk.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class NotificationService {

    private final NotificationMapper notificationMapper;
    private final UserService userService;

    public NotificationService(NotificationMapper notificationMapper, UserService userService) {
        this.notificationMapper = notificationMapper;
        this.userService = userService;
    }

    /**
     * 发送站内通知；不给自己发重复通知
     */
    @Transactional
    public void send(Long userId, Long actorId, String type, String title, String content,
                     String targetType, Long targetId) {
        if (userId == null || (actorId != null && Objects.equals(userId, actorId))) {
            return;
        }
        Notification n = new Notification();
        n.setUserId(userId);
        n.setActorId(actorId);
        n.setType(type);
        n.setTitle(truncate(title, 120));
        n.setContent(truncate(content, 500));
        n.setTargetType(targetType);
        n.setTargetId(targetId);
        n.setIsRead(0);
        notificationMapper.insert(n);
    }

    public PageResult<NotificationVO> page(PageQuery query, String type, Integer isRead) {
        Long userId = SecurityUtils.userId();
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .orderByDesc(Notification::getCreateTime)
                .orderByDesc(Notification::getId);
        if (StringUtils.isNotBlank(type)) {
            wrapper.eq(Notification::getType, type.trim());
        }
        if (isRead != null) {
            wrapper.eq(Notification::getIsRead, isRead);
        }
        Page<Notification> page = notificationMapper.selectPage(
                new Page<>(query.getCurrent(), query.getSize()), wrapper);
        List<Notification> records = page.getRecords();
        Set<Long> actorIds = records.stream().map(Notification::getActorId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> actors = userService.mapByIds(actorIds);

        List<NotificationVO> vos = new ArrayList<>();
        for (Notification n : records) {
            NotificationVO vo = new NotificationVO();
            vo.setId(n.getId());
            vo.setUserId(n.getUserId());
            vo.setActorId(n.getActorId());
            vo.setType(n.getType());
            vo.setTitle(n.getTitle());
            vo.setContent(n.getContent());
            vo.setTargetType(n.getTargetType());
            vo.setTargetId(n.getTargetId());
            vo.setIsRead(n.getIsRead());
            vo.setCreateTime(n.getCreateTime());
            if (n.getActorId() != null) {
                User actor = actors.get(n.getActorId());
                vo.setActorNickname(actor == null ? "已注销用户"
                        : StringUtils.isBlank(actor.getNickname()) ? actor.getUsername() : actor.getNickname());
                vo.setActorAvatar(actor == null ? null : actor.getAvatar());
            } else {
                vo.setActorNickname("系统通知");
            }
            vos.add(vo);
        }
        return PageResult.of(vos, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public long unreadCount(Long userId) {
        if (userId == null) {
            return 0;
        }
        Long count = notificationMapper.selectCount(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0));
        return count == null ? 0 : count;
    }

    @Transactional
    public void markRead(Long id) {
        Long userId = SecurityUtils.userId();
        Notification n = notificationMapper.selectById(id);
        if (n == null || !Objects.equals(n.getUserId(), userId)) {
            throw new BizException(404, "通知不存在");
        }
        if (n.getIsRead() == null || n.getIsRead() == 0) {
            notificationMapper.update(null, new LambdaUpdateWrapper<Notification>()
                    .eq(Notification::getId, id)
                    .set(Notification::getIsRead, 1));
        }
    }

    @Transactional
    public void markAllRead() {
        Long userId = SecurityUtils.userId();
        notificationMapper.update(null, new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0)
                .set(Notification::getIsRead, 1));
    }

    @Transactional
    public void delete(Long id) {
        Long userId = SecurityUtils.userId();
        Notification n = notificationMapper.selectById(id);
        if (n == null || !Objects.equals(n.getUserId(), userId)) {
            throw new BizException(404, "通知不存在");
        }
        notificationMapper.deleteById(id);
    }

    private String truncate(String text, int max) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        if (trimmed.length() <= max) {
            return trimmed;
        }
        return trimmed.substring(0, max - 3) + "...";
    }
}
