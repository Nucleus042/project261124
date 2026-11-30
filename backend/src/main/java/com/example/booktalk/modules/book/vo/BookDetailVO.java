package com.example.booktalk.modules.book.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class BookDetailVO extends BookVO {

    private long wantCount;
    private long readingCount;
    private long readCount;
    private long listCount;
}