package com.example.forum.dto;

import lombok.Data;

@Data
public class FriendVO {
    private Long id;           // 好友的用户ID
    private String username;     // 好友用户名（若有备注优先显示备注）
    private String avatar;       // 好友头像
    private String remark;
    private String uid;
}