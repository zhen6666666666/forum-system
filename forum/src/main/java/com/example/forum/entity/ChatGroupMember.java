package com.example.forum.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ChatGroupMember {
    private Long id;
    private Long groupId;
    private Long userId;
    private Integer status; // 0-待同意, 1-已同意, 2-已拒绝
    private LocalDateTime joinTime;
}