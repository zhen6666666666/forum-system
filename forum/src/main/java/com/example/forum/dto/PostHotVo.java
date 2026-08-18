package com.example.forum.dto;

import lombok.Data;

@Data
public class PostHotVo {
    private Long id;
    private String title;
    private String content;
    private Double score; // Redis 中的实时热度值
}