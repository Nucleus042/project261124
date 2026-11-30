package com.example.booktalk.modules.report.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ReportHandleDTO {

    /** 1 已处理（举报成立） 2 已驳回 */
    @NotNull(message = "请选择处理结果")
    @Min(value = 1, message = "处理结果不合法")
    @Max(value = 2, message = "处理结果不合法")
    private Integer status;

    @Size(max = 255, message = "处理说明不能超过 255 个字符")
    private String handleResult;

    /** 是否同时下架被举报内容 */
    private Boolean deleteContent = false;
}