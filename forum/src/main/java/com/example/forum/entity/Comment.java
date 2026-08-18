package com.example.forum.entity;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class Comment {
    private Long id;
    private Long postId;
    private Long userId;
    private String content;
    private LocalDateTime createTime;
    private String username;
    private String avatar;
    private Boolean isAuthor;
    private Long parentId;
    private List<Comment> replyList;
    private Integer likeCount = 0; // 点赞数量
    private Boolean isLiked = false;  // 当前用户是否已点赞
    private Long targetUserId;
    private String targetUsername;
}