package com.example.booktalk.modules.booklist.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("book_list_item")
public class BookListItem {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long listId;
    private Long bookId;
    private Integer sort;
    private String note;
    private LocalDateTime createTime;
}
