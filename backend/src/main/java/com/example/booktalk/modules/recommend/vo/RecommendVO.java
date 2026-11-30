package com.example.booktalk.modules.recommend.vo;

import com.example.booktalk.modules.recommend.entity.Recommend;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class RecommendVO extends Recommend {

    private String nickname;
    private String categoryName;
    /** 审核通过后对应书籍的平均分（用于前端展示） */
    private java.math.BigDecimal bookAvgScore;
}