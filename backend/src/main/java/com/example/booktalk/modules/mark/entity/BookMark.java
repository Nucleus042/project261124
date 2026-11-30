package com.example.booktalk.modules.mark.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 书籍标记：1 想读 2 在读 3 读过（取消标记为物理删除）
 */
@Data
@TableName("book_mark")
public class BookMark {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long bookId;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}