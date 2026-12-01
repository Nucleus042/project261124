package com.example.booktalk.modules.message.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PrivateMessageDTO {

    @NotNull(message = "接收者不能为空")
    private Long receiverId;

    @NotBlank(message = "私信内容不能为空")
    @Size(max = 1000, message = "私信内容不能超过 1000 个字符")
    private String content;
}
