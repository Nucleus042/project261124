package com.example.booktalk.modules.book.dto;

import com.example.booktalk.common.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class BookQuery extends PageQuery {

    private Long categoryId;
    private Double minScore;
    private Double maxScore;
    private Integer minReviews;
    private Integer minMarks;
    private String author;
    private Boolean hasSource;
    /** 7d / 30d / 90d */
    private String timeRange;
    /** 管理端使用：1 上架 0 下架 */
    private Integer status;
}