package com.example.forum.service;

import com.example.forum.entity.User;
import java.util.List;
import java.util.Map;

public interface UserFollowService {
    // 切换关注状态 (已关注则取消，未关注则添加)
    boolean toggleFollow(Long followUserId);

    // 检查当前登录用户是否关注了目标用户
    boolean isFollowing(Long followUserId);

    // 获取某人的关注列表
    List<Map<String, Object>>  getFollowingList(Long userId);

    // 获取某人的粉丝列表
    List<Map<String, Object>>  getFollowerList(Long userId);

    // 获取关注数与粉丝数数据
    Map<String, Integer> getFollowCounts(Long userId);

    boolean isFollowed(Long userId, Long followUserId);
}