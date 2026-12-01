package com.example.booktalk.modules.admin.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class OperationLogVO {

    private Long id;
    private Long adminId;
    private String adminUsername;
    private String adminNickname;
    private String module;
    private String action;
    private String targetType;
    private Long targetId;
    private String detail;
    private LocalDateTime createTime;
}
