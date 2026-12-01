package com.example.booktalk.modules.forum.vo;

import com.example.booktalk.modules.forum.entity.Post;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class PostVO extends Post {

    private String nickname;
    private String avatar;
    private Integer authorLevel;
    private String authorLevelName;
    private String boardName;
    private boolean liked;
    private List<ReplyVO> replies;
}