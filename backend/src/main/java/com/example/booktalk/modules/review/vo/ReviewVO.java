package com.example.booktalk.modules.review.vo;

import com.example.booktalk.modules.review.entity.Review;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class ReviewVO extends Review {

    private String nickname;
    private String avatar;
    private Integer authorLevel;
    private String authorLevelName;
    private String bookTitle;
    private boolean liked;
    /** 长评：内容长度 >= 200 */
    private boolean longReview;
    private List<ReviewReplyVO> replies;
}