package com.example.booktalk.modules.booklist.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("book_list_subscribe")
public class BookListSubscribe {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long listId;
    private Long userId;
    private LocalDateTime createTime;
}