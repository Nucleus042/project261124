package com.example.booktalk.modules.forum.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ReplyDTO {

    private Long parentId;

    @NotBlank(message = "回复内容不能为空")
    @Size(max = 5000, message = "回复内容不能超过 5000 个字符")
    private String content;
}