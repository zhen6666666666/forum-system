package com.example.forum.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class User {
    private Long id;
    private String uid;
    private String openid;
    private String username;
    private String password;
    private String avatar;
    private Integer role;       //1-管理员，0-普通用户
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private String bio;
    public String getBio() {
        return bio;
    }
    public void setBio(String bio) {
        this.bio = bio;
    }
    private Boolean isFollowed;
    private Boolean isFollowingMe;
    private Boolean isMutual;
}