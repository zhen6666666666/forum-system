package com.example.forum.service.impl;

import com.example.forum.entity.SearchVo;
import com.example.forum.entity.User;
import com.example.forum.mapper.BoardMapper;
import com.example.forum.mapper.PostMapper;
import com.example.forum.mapper.UserFollowMapper;
import com.example.forum.mapper.UserMapper;
import com.example.forum.service.SearchService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;

@Service
public class SearchServiceImpl implements SearchService {

    @Resource
    private PostMapper postMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private BoardMapper boardMapper;

    @Resource
    private UserFollowMapper userFollowMapper;

    @Override
    public SearchVo globalSearch(String keyword) {
        return globalSearch(keyword, null);
    }

    @Override
    public SearchVo globalSearch(String keyword, Long currentUserId) {
        SearchVo vo = new SearchVo();

        // 如果关键词为空，直接返回空对象
        if (keyword == null || keyword.trim().isEmpty()) {
            return vo;
        }

        // 1. 搜帖子与板块（已传入 currentUserId 过滤黑名单相关的帖子）
        vo.setPosts(postMapper.searchPosts(keyword, currentUserId));
        vo.setBoards(boardMapper.searchBoards(keyword));

        // 2. 搜用户
        List<User> users = userMapper.searchUsers(keyword);

        // 3. 💡 如果用户已登录，匹配比对关注状态
        if (currentUserId != null && users != null && !users.isEmpty()) {
            // 查询当前登录用户关注的所有人 ID 集合
            Set<Long> followedUserIds = userFollowMapper.selectFollowedUserIdsByUserId(currentUserId);
            // 查询关注了当前登录人的所有粉丝 ID 集合
            Set<Long> followerUserIds = userFollowMapper.selectFollowerUserIdsByUserId(currentUserId);

            for (User user : users) {
                if (user.getId() != null) {
                    boolean isFollowed = followedUserIds != null && followedUserIds.contains(user.getId());
                    boolean isFollowingMe = followerUserIds != null && followerUserIds.contains(user.getId());

                    user.setIsFollowed(isFollowed);
                    user.setIsFollowingMe(isFollowingMe);
                    user.setIsMutual(isFollowed && isFollowingMe);
                }
            }
        }

        vo.setUsers(users);
        return vo;
    }
}