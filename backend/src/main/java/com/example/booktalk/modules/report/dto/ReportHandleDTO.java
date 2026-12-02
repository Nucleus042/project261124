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

    /** 是否同时下架被举报内容（默认删除） */
    private Boolean deleteContent = true;

    /** 扣除被举报人积分（0 表示不扣分） */
    @Min(value = 0, message = "扣分不能为负数")
    @Max(value = 100, message = "单次扣分不能超过 100")
    private Integer deductPoints = 10;
}