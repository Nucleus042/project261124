package com.example.booktalk.modules.report.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ReportDTO {

    @NotBlank(message = "举报对象类型不能为空")
    @Pattern(regexp = "review|book_list|post", message = "举报对象类型不合法")
    private String targetType;

    @NotNull(message = "举报对象不能为空")
    private Long targetId;

    @NotBlank(message = "请填写举报理由")
    @Size(max = 255, message = "举报理由不能超过 255 个字符")
    private String reason;
}