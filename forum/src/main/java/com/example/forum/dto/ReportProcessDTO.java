package com.example.forum.dto;

import lombok.Data;

@Data
public class ReportProcessDTO {
    private Long reportId;  // 举报单ID
    private Long postId;    // 被举报帖子ID
    private String action;  // 操作类型：ACCEPT / REJECT
}