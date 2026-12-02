package com.example.booktalk.modules.user.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserVO {

    private Long id;
    private String username;
    private String nickname;
    private String email;
    private String avatar;
    private String bio;
    private String role;
    private Integer status;
    private Integer points;
    private Integer level;
    private String levelName;
    private Integer nextLevelPoints;
    private LocalDateTime createTime;
    private boolean admin;
    private boolean superAdmin;
}