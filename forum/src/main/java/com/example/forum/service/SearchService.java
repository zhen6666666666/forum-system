package com.example.forum.service;

import com.example.forum.entity.SearchVo;

public interface SearchService {
    SearchVo globalSearch(String keyword);

    // 支持传入当前登录用户 ID，用于比对关注状态
    SearchVo globalSearch(String keyword, Long currentUserId);
}