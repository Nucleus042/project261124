package com.example.booktalk.modules.booklist.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BookListItemDTO {

    @NotNull(message = "请选择书籍")
    private Long bookId;

    @Size(max = 255, message = "推荐语不能超过 255 个字符")
    private String note;
}