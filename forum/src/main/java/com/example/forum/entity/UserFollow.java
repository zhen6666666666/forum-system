package com.example.forum.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserFollow {
    private Long id;
    private Long userId;       // 关注者 ID
    private Long followUserId; // 被关注者 ID
    private LocalDateTime createTime;
}