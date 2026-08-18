package com.example.forum.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ChatGroup {
    private Long id;
    private String name;
    private Long ownerId;
    private Integer status; // 0-待成立, 1-已成立, 2-已解散
    private LocalDateTime createTime;
}