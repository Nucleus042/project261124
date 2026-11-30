package com.example.booktalk.modules.review.vo;

import com.example.booktalk.modules.review.entity.ReviewReply;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ReviewReplyVO extends ReviewReply {

    private String nickname;
    private String avatar;
    private String replyToNickname;
}