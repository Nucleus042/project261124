package com.example.booktalk.modules.booklist.vo;

import com.example.booktalk.modules.booklist.entity.BookList;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class BookListVO extends BookList {

    private String nickname;
    private String avatar;
    private Integer authorLevel;
    private String authorLevelName;
    private long itemCount;
    private boolean subscribed;
    private List<BookListItemVO> books;
}