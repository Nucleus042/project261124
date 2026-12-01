package com.example.booktalk.modules.point.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("point_log")
public class PointLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String action;
    private Integer delta;
    private Integer balance;
    private String refType;
    private Long refId;
    private String remark;
    private LocalDateTime createTime;
}
