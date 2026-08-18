package com.example.forum.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class FriendApply {
    private Long id;
    private Long fromUserId;
    private Long toUserId;
    private String reason;
    private Integer status; // 0-待处理, 1-已同意, 2-已拒绝
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String fromUsername;

    @TableField(exist = false)
    private String fromAvatar;
}