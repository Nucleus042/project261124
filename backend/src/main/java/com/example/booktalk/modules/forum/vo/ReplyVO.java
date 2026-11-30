package com.example.booktalk.modules.forum.vo;

import com.example.booktalk.modules.forum.entity.Reply;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ReplyVO extends Reply {

    private String nickname;
    private String avatar;
    private String replyToNickname;
}