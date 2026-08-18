package com.example.forum.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Board {
    private Long id;
    private String name;
    private String description;
    private String icon;
    private Integer postCount;
    private LocalDateTime createTime;
}