package com.example.booktalk.modules.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ReviewDTO {

    @NotNull(message = "书籍不能为空")
    private Long bookId;

    @NotNull(message = "请选择评分")
    @Min(value = 1, message = "评分最低 1 星")
    @Max(value = 5, message = "评分最高 5 星")
    private Integer score;

    @NotBlank(message = "书评内容不能为空")
    @Size(min = 5, max = 5000, message = "书评内容需为 5-5000 个字符")
    private String content;
}