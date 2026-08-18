package com.example.forum.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Interaction {
    private Long id;
    private Long userId;
    private Long postId;
    private Integer type; // 1-点赞，2-收藏
    private LocalDateTime createTime;
}