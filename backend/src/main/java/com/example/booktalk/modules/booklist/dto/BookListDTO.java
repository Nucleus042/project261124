package com.example.booktalk.modules.booklist.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BookListDTO {

    @NotBlank(message = "书单名称不能为空")
    @Size(max = 100, message = "书单名称不能超过 100 个字符")
    private String title;

    @Size(max = 500, message = "书单简介不能超过 500 个字符")
    private String description;

    /** 1 公开 0 私密 */
    private Integer isPublic = 1;
}