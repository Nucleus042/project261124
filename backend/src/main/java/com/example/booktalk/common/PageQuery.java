package com.example.booktalk.common;

import lombok.Data;

/**
 * 通用分页查询参数
 */
@Data
public class PageQuery {

    private long current = 1;
    private long size = 10;
    private String keyword;
    private String sortBy;

    public long getCurrent() {
        return current < 1 ? 1 : current;
    }

    public long getSize() {
        if (size < 1) {
            return 10;
        }
        return Math.min(size, 100);
    }
}
