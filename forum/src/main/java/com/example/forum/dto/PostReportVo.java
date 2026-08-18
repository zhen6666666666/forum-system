package com.example.forum.dto;

import lombok.Data;
import java.util.Date;

@Data
public class PostReportVo {
    private Long id;              // 举报单ID
    private Long postId;          // 被举报帖子ID
    private String postTitle;     // 帖子标题
    private String postContent;   // 帖子内容
    private Long postAuthorId;    // 帖子作者ID
    private String postAuthor;    // 帖子作者昵称
    private Long reporterId;      // 举报人ID
    private String reporterName;  // 举报人昵称
    private String reason;        // 举报原因
    private String status;        // 状态: PENDING / PROCESSED / REJECTED
    private Date createTime;      // 举报时间
}