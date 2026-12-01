package com.example.booktalk.modules.book.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class CategoryTreeVO {

    private Long id;
    private String name;
    private Long parentId;
    private Integer sort;
    private long bookCount;
    private List<CategoryTreeVO> children = new ArrayList<>();
}
