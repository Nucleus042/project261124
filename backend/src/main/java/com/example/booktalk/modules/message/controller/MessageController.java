package com.example.booktalk.modules.message.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.common.RateLimiter;
import com.example.booktalk.common.Result;
import com.example.booktalk.modules.message.dto.PrivateMessageDTO;
import com.example.booktalk.modules.message.service.NotificationService;
import com.example.booktalk.modules.message.service.PrivateMessageService;
import com.example.booktalk.modules.message.vo.ConversationVO;
import com.example.booktalk.modules.message.vo.NotificationVO;
import com.example.booktalk.modules.message.vo.PrivateMessageVO;
import com.example.booktalk.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@SaCheckLogin
public class MessageController {

    private final NotificationService notificationService;
    private final PrivateMessageService privateMessageService;
    private final RateLimiter rateLimiter;

    public MessageController(NotificationService notificationService,
                             PrivateMessageService privateMessageService,
                             RateLimiter rateLimiter) {
        this.notificationService = notificationService;
        this.privateMessageService = privateMessageService;
        this.rateLimiter = rateLimiter;
    }

    // ------------------------------ 站内通知

    @GetMapping("/notifications")
    public Result<PageResult<NotificationVO>> notifications(PageQuery query,
                                                            @RequestParam(required = false) String type,
                                                            @RequestParam(required = false) Integer isRead) {
        return Result.ok(notificationService.page(query, type, isRead));
    }

    @PutMapping("/notifications/{id}/read")
    public Result<Void> markNotificationRead(@PathVariable Long id) {
        notificationService.markRead(id);
        return Result.ok();
    }

    @PutMapping("/notifications/read-all")
    public Result<Void> markAllNotificationsRead() {
        notificationService.markAllRead();
        return Result.ok();
    }

    @DeleteMapping("/notifications/{id}")
    public Result<Void> deleteNotification(@PathVariable Long id) {
        notificationService.delete(id);
        return Result.ok();
    }

    // ------------------------------ 私信

    @GetMapping("/messages/conversations")
    public Result<List<ConversationVO>> conversations() {
        return Result.ok(privateMessageService.conversations());
    }

    @GetMapping("/messages/with/{peerId}")
    public Result<PageResult<PrivateMessageVO>> messages(@PathVariable Long peerId, PageQuery query) {
        return Result.ok(privateMessageService.messages(peerId, query));
    }

    @PostMapping("/messages")
    public Result<PrivateMessageVO> send(@Valid @RequestBody PrivateMessageDTO dto) {
        rateLimiter.check("dm:" + SecurityUtils.userId(), 30, 60, "发送私信过于频繁，请稍后再试");
        return Result.ok(privateMessageService.send(dto));
    }

    @PutMapping("/messages/with/{peerId}/read")
    public Result<Void> markConversationRead(@PathVariable Long peerId) {
        privateMessageService.markConversationRead(peerId);
        return Result.ok();
    }

    // ------------------------------ 未读汇总

    @GetMapping("/messages/unread-summary")
    public Result<Map<String, Long>> unreadSummary() {
        Long userId = SecurityUtils.userId();
        long notifications = notificationService.unreadCount(userId);
        long messages = privateMessageService.unreadCount(userId);
        Map<String, Long> data = new HashMap<>();
        data.put("notifications", notifications);
        data.put("messages", messages);
        data.put("total", notifications + messages);
        return Result.ok(data);
    }
}
