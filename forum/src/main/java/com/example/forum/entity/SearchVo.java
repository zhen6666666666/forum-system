package com.example.forum.entity;

import lombok.Data;
import java.util.List;

@Data
public class SearchVo {
    private List<Post> posts;   // 匹配到的帖子列表
    private List<User> users;   // 匹配到的用户列表
    private List<Board> boards; // 匹配到的板块列表
}