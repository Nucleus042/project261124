package com.example.booktalk.modules.message.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NotificationVO {

    private Long id;
    private Long userId;
    private Long actorId;
    private String actorNickname;
    private String actorAvatar;
    private String type;
    private String title;
    private String content;
    private String targetType;
    private Long targetId;
    private Integer isRead;
    private LocalDateTime createTime;
}
