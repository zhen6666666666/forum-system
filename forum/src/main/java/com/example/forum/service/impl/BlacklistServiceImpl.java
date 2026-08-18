package com.example.forum.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.forum.entity.Blacklist;
import com.example.forum.entity.User;
import com.example.forum.mapper.BlacklistMapper;
import com.example.forum.mapper.UserMapper;
import com.example.forum.service.BlacklistService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class BlacklistServiceImpl extends ServiceImpl<BlacklistMapper, Blacklist> implements BlacklistService {

    @Autowired
    private UserMapper userMapper;

    @Override
    @Transactional
    public boolean addBlacklist(Long userId, Long targetUserId) {
        if (userId.equals(targetUserId)) {
            throw new RuntimeException("不能拉黑自己");
        }

        // 检查是否已经拉黑
        Long count = this.count(new LambdaQueryWrapper<Blacklist>()
                .eq(Blacklist::getUserId, userId)
                .eq(Blacklist::getTargetUserId, targetUserId));

        if (count > 0) {
            return true; // 已经是拉黑状态
        }

        Blacklist blacklist = new Blacklist();
        blacklist.setUserId(userId);
        blacklist.setTargetUserId(targetUserId);
        return this.save(blacklist);
    }

    @Override
    public boolean removeBlacklist(Long userId, Long targetUserId) {
        return this.remove(new LambdaQueryWrapper<Blacklist>()
                .eq(Blacklist::getUserId, userId)
                .eq(Blacklist::getTargetUserId, targetUserId));
    }

    @Override
    public List<User> getBlacklistUsers(Long userId) {
        // 1. 查询我拉黑的所有 target_user_id
        List<Blacklist> list = this.list(new LambdaQueryWrapper<Blacklist>()
                .eq(Blacklist::getUserId, userId)
                .select(Blacklist::getTargetUserId));

        if (list.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> targetUserIds = list.stream()
                .map(Blacklist::getTargetUserId)
                .collect(Collectors.toList());

        // 2. 根据用户 ID 列表查询黑名单用户的详细信息（头像、昵称等）
        return userMapper.selectBatchIds(targetUserIds);
    }
}