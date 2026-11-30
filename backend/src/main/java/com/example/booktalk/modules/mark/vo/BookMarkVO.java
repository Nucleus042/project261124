package com.example.booktalk.modules.mark.vo;

import com.example.booktalk.modules.mark.entity.BookMark;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
public class BookMarkVO extends BookMark {

    private String bookTitle;
    private String bookAuthor;
    private String bookCover;
    private BigDecimal avgScore;
    private Integer reviewCount;
}