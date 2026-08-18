package com.example.forum.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("blacklist")
public class Blacklist {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;        // 当前用户ID

    private Long targetUserId;  // 被拉黑用户ID

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}