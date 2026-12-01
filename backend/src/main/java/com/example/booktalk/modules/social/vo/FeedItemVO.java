package com.example.booktalk.modules.social.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FeedItemVO {

    /** review | booklist */
    private String type;
    private Long id;
    private Long userId;
    private String nickname;
    private String avatar;
    private Integer authorLevel;
    private String authorLevelName;
    private LocalDateTime createTime;

    // 书评字段
    private Long bookId;
    private String bookTitle;
    private String bookCover;
    private Integer score;
    private String content;
    private Integer likeCount;
    private Integer replyCount;
    private Integer featured;

    // 书单字段
    private String title;
    private String description;
    private long itemCount;
    private Integer subscribeCount;
}
