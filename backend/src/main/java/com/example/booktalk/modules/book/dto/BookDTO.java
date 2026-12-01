package com.example.booktalk.modules.book.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BookDTO {

    @NotBlank(message = "书名不能为空")
    @Size(max = 150, message = "书名不能超过 150 个字符")
    private String title;

    @NotBlank(message = "作者不能为空")
    @Size(max = 100, message = "作者不能超过 100 个字符")
    private String author;

    @Size(max = 5000, message = "简介不能超过 5000 个字符")
    private String intro;

    @Size(max = 255, message = "封面地址不能超过 255 个字符")
    private String cover;
    private Long categoryId;

    @Size(max = 500, message = "来源链接不能超过 500 个字符")
    private String sourceUrl;

    private Integer status;
}