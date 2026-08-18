package com.example.forum.service.impl;

import com.example.forum.entity.User;
import com.example.forum.mapper.UserFollowMapper;
import com.example.forum.service.UserFollowService;
import com.example.forum.utils.UserContext;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.*;

@Service
public class UserFollowServiceImpl implements UserFollowService {

    @Resource
    private UserFollowMapper userFollowMapper;

    @Override
    public boolean toggleFollow(Long followUserId) {
        Long currentUserId = UserContext.getUserId();
        if (currentUserId.equals(followUserId)) {
            throw new RuntimeException("不能关注你自己哦！");
        }

        // 判断是否已关注
        boolean followed = userFollowMapper.countFollow(currentUserId, followUserId) > 0;
        if (followed) {
            // 已关注 -> 取消关注
            userFollowMapper.deleteFollow(currentUserId, followUserId);
            return false; // 返回最新的关注状态：未关注
        } else {
            // 未关注 -> 添加关注
            userFollowMapper.insertFollow(currentUserId, followUserId);
            return true;  // 返回最新的关注状态：已关注
        }
    }

    @Override
    public boolean isFollowing(Long followUserId) {
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) return false;
        return userFollowMapper.countFollow(currentUserId, followUserId) > 0;
    }

    @Override
    public List<Map<String, Object>> getFollowingList(Long userId) {
        Long currentUserId = UserContext.getUserId();
        List<User> list = userFollowMapper.selectFollowingList(userId);

        // 💡 1. 批量查出关注了当前登录人的粉丝 ID 集合（用来判断对方是否关注了我）
        Set<Long> followerUserIds = (currentUserId != null) ?
                userFollowMapper.selectFollowerUserIdsByUserId(currentUserId) : Collections.emptySet();
        // 💡 2. 查出当前登录人关注的所有人（防止看别人空间关注列表时判定失误）
        Set<Long> followedUserIds = (currentUserId != null) ?
                userFollowMapper.selectFollowedUserIdsByUserId(currentUserId) : Collections.emptySet();

        List<Map<String, Object>> result = new ArrayList<>();
        for (User u : list) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", u.getId());
            map.put("username", u.getUsername());
            map.put("avatar", u.getAvatar());
            map.put("uid", u.getUid());

            // 我是否关注了该用户
            boolean isFollowed = (userId.equals(currentUserId)) || followedUserIds.contains(u.getId());
            // 该用户是否关注了我
            boolean isFollowingMe = followerUserIds.contains(u.getId());

            map.put("isFollowed", isFollowed);
            map.put("isFollowingMe", isFollowingMe);
            map.put("isMutual", isFollowed && isFollowingMe); // 双向关注即为互相关注

            result.add(map);
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> getFollowerList(Long userId) {
        Long currentUserId = UserContext.getUserId();
        List<User> list = userFollowMapper.selectFollowerList(userId);

        //  查出当前登录人关注的所有人（用于判定粉丝列表中哪些我已经回关了）
        Set<Long> followedUserIds = (currentUserId != null) ?
                userFollowMapper.selectFollowedUserIdsByUserId(currentUserId) : Collections.emptySet();
        // 查出关注当前登录人的所有人
        Set<Long> followerUserIds = (currentUserId != null) ?
                userFollowMapper.selectFollowerUserIdsByUserId(currentUserId) : Collections.emptySet();

        List<Map<String, Object>> result = new ArrayList<>();
        for (User u : list) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", u.getId());
            map.put("username", u.getUsername());
            map.put("avatar", u.getAvatar());
            map.put("uid", u.getUid());

            boolean isFollowed = followedUserIds.contains(u.getId());
            boolean isFollowingMe = (userId.equals(currentUserId)) || followerUserIds.contains(u.getId());

            map.put("isFollowed", isFollowed);
            map.put("isFollowingMe", isFollowingMe);
            map.put("isMutual", isFollowed && isFollowingMe);

            result.add(map);
        }
        return result;
    }

    @Override
    public Map<String, Integer> getFollowCounts(Long userId) {
        Map<String, Integer> counts = new HashMap<>();
        counts.put("followingCount", userFollowMapper.countFollowing(userId));
        counts.put("followerCount", userFollowMapper.countFollowers(userId));
        return counts;
    }

    @Override
    public boolean isFollowed(Long userId, Long followUserId) {
        if (userId == null || followUserId == null) {
            return false;
        }
        return userFollowMapper.countFollow(userId, followUserId) > 0;
    }
}