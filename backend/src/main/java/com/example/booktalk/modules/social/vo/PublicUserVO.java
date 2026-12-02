package com.example.booktalk.modules.social.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PublicUserVO {

    private Long id;
    private String username;
    private String nickname;
    private String avatar;
    private String bio;
    private Integer points;
    private Integer level;
    private String levelName;
    private LocalDateTime createTime;
    private boolean admin;
    private boolean superAdmin;
    private long followerCount;
    private long followingCount;
    private long reviewCount;
    private long bookListCount;
    private long postCount;
    private boolean followed;
}
