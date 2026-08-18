package com.example.forum.controller;

import com.example.forum.config.Result;
import com.example.forum.entity.User;
import com.example.forum.service.UserFollowService;
import com.example.forum.utils.UserContext;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user/follow")
public class UserFollowController {

    @Resource
    private UserFollowService userFollowService;

    /**
     * 1. 切换关注/取消关注
     * @param followUserId 被关注的目标用户 ID
     * @return true: 当前为已关注, false: 当前为已取消
     */
    @PostMapping("/toggle")
    public Result<Boolean> toggleFollow(@RequestParam("followUserId") Long followUserId) {
        try {
            boolean isFollowed = userFollowService.toggleFollow(followUserId);
            return Result.success(isFollowed);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 2. 查询是否关注某人
     */
    @GetMapping("/status")
    public Result<Map<String, Boolean>> getFollowStatus(@RequestParam("followUserId") Long followUserId) {
        Long currentUserId = UserContext.getUserId();
        Map<String, Boolean> result = new HashMap<>();

        if (currentUserId == null) {
            result.put("isFollowed", false);
            result.put("isFollowingMe", false);
            result.put("isMutual", false);
            return Result.success(result);
        }

        // 1. 我是否关注了对方
        boolean isFollowed = userFollowService.isFollowed(currentUserId, followUserId);
        // 2. 对方是否关注了我（调换参数顺序即可）
        boolean isFollowingMe = userFollowService.isFollowed(followUserId, currentUserId);

        result.put("isFollowed", isFollowed);
        result.put("isFollowingMe", isFollowingMe);
        result.put("isMutual", isFollowed && isFollowingMe);

        return Result.success(result);
    }

    /**
     * 3. 获取某人的关注列表
     */
    @GetMapping("/followingList")
    public Result<List<Map<String, Object>>> getFollowingList(@RequestParam(value = "userId", required = false) Long userId) {
        Long targetId = (userId != null) ? userId : com.example.forum.utils.UserContext.getUserId();
        return Result.success(userFollowService.getFollowingList(targetId));
    }

    /**
     * 4. 获取某人的粉丝列表
     */
    @GetMapping("/followersList")
    public Result<List<Map<String, Object>>> getFollowersList(@RequestParam(value = "userId", required = false) Long userId) {
        Long targetId = (userId != null) ? userId : com.example.forum.utils.UserContext.getUserId();
        return Result.success(userFollowService.getFollowerList(targetId));
    }

    /**
     * 5. 获取某人的关注数与粉丝数统计
     */
    @GetMapping("/counts")
    public Result<Map<String, Integer>> getFollowCounts(@RequestParam(value = "userId", required = false) Long userId) {
        Long targetId = (userId != null) ? userId : com.example.forum.utils.UserContext.getUserId();
        return Result.success(userFollowService.getFollowCounts(targetId));
    }
}