package com.example.booktalk.modules.book.dto;

import com.example.booktalk.common.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class BookQuery extends PageQuery {

    private Long categoryId;
    private Double minScore;
    /** 管理端使用：1 上架 0 下架 */
    private Integer status;
}