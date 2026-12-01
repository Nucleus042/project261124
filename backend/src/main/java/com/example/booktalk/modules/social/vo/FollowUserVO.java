package com.example.booktalk.modules.social.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FollowUserVO {

    private Long id;
    private String nickname;
    private String avatar;
    private String bio;
    private Integer points;
    private Integer level;
    private String levelName;
    private boolean followed;
    private LocalDateTime followTime;
}
