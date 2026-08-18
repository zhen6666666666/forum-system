package com.example.forum.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Post {
    private Long id;
    private Long userId;
    private Long boardId;
    private String title;
    private String content;
    private String mediaUrls;
    private String fileUrl;   // 附件文件地址
    private String fileName;  // 附件原始文件名
    private Integer status;       // 0-审核中，1-审核通过，2-被驳回
    private String rejectReason;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer likeCount;
    private Boolean isLiked;
    private Integer favoriteCount;
    private Boolean isFavorited;
    private String username;
    private String avatar;
    private String boardName;
    public String getBoardName() {
        return boardName;
    }
    public void setBoardName(String boardName) {
        this.boardName = boardName;
    }
}