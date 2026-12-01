package com.example.booktalk.modules.message.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ConversationVO {

    private Long peerId;
    private String peerNickname;
    private String peerAvatar;
    private Integer peerLevel;
    private String peerLevelName;
    private String lastMessage;
    private LocalDateTime lastTime;
    private long unreadCount;
}
