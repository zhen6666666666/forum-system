package com.example.forum.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.forum.entity.Blacklist;
import com.example.forum.entity.User;

import java.util.List;

public interface BlacklistService extends IService<Blacklist> {
    // 拉黑用户
    boolean addBlacklist(Long userId, Long targetUserId);

    // 移除黑名单
    boolean removeBlacklist(Long userId, Long targetUserId);

    // 获取我的黑名单列表（带用户信息）
    List<User> getBlacklistUsers(Long userId);
}