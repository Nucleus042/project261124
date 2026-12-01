package com.example.booktalk.modules.forum.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class PostUpdateDTO {

    @Min(0)
    @Max(1)
    private Integer featured;

    @Min(0)
    @Max(1)
    private Integer top;

    @Min(0)
    @Max(1)
    private Integer status;
}