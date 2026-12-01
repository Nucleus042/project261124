package com.example.booktalk.modules.notice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class NoticeDTO {

    @NotBlank(message = "标题不能为空")
    @Size(max = 100, message = "标题不能超过 100 个字符")
    private String title;

    @Size(max = 5000, message = "内容不能超过 5000 个字符")
    private String content;

    @Min(1)
    @Max(2)
    private Integer type = 1;

    @Size(max = 255, message = "配图地址不能超过 255 个字符")
    private String image;
    private Integer sort = 0;

    @Min(0)
    @Max(1)
    private Integer status = 1;
}