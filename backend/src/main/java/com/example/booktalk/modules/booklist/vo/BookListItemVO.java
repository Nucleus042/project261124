package com.example.booktalk.modules.booklist.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class BookListItemVO {

    private Long id;
    private Long bookId;
    private Integer sort;
    private String note;
    private String bookTitle;
    private String bookAuthor;
    private String bookCover;
    private BigDecimal avgScore;
    private Integer reviewCount;
}