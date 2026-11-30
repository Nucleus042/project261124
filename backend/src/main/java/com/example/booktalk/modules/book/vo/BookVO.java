package com.example.booktalk.modules.book.vo;

import com.example.booktalk.modules.book.entity.Book;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class BookVO extends Book {

    private String categoryName;
    /** 当前登录用户对该书的标记状态，未登录或未标记为 null */
    private Integer myMark;
}