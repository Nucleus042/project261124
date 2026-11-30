package com.example.booktalk.modules.forum.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PostDTO {

    @NotNull(message = "请选择板块")
    private Long boardId;

    @NotBlank(message = "标题不能为空")
    @Size(min = 2, max = 150, message = "标题需为 2-150 个字符")
    private String title;

    @NotBlank(message = "内容不能为空")
    @Size(min = 2, max = 20000, message = "内容需为 2-20000 个字符")
    private String content;
}