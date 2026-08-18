package com.example.forum.controller;

import com.example.forum.config.Result;
import com.example.forum.entity.User;
import com.example.forum.service.BlacklistService;
import com.example.forum.service.UserService;
import com.example.forum.utils.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/blacklist")
public class BlacklistController {

    @Autowired
    private BlacklistService blacklistService;

    @Autowired
    private UserService userService;

    // 统一获取登录用户ID
    private Long getCurrentUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new RuntimeException("未登录或 Token 已失效");
        }
        return userId;
    }

    /**
     * 获取黑名单列表
     */
    @GetMapping("/list")
    public Result<List<User>> getBlacklist() {
        Long userId = getCurrentUserId();
        List<User> blacklist = blacklistService.getBlacklistUsers(userId);
        return Result.success(blacklist);
    }

    /**
     * 添加黑名单
     */
    @PostMapping("/add")
    public Result<String> addBlacklist(@RequestBody Map<String, Long> params) {
        Long userId = getCurrentUserId();
        Long targetUserId = params.get("targetUserId");
        if (targetUserId == null) {
            return Result.error("目标用户ID不能为空");
        }

        User targetUser = userService.getById(targetUserId);
        if (targetUser != null && targetUser.getRole() != null && targetUser.getRole() == 1) {
            return Result.error("管理员账号无法被拉黑！");
        }

        boolean success = blacklistService.addBlacklist(userId, targetUserId);
        return success ? Result.success("拉黑成功") : Result.error("操作失败");
    }

    /**
     * 移除黑名单
     */
    @PostMapping("/remove")
    public Result<String> removeBlacklist(@RequestBody Map<String, Long> params) {
        Long userId = getCurrentUserId();
        Long targetUserId = params.get("targetUserId");
        if (targetUserId == null) {
            return Result.error("目标用户ID不能为空");
        }
        boolean success = blacklistService.removeBlacklist(userId, targetUserId);
        return success ? Result.success("移除成功") : Result.error("操作失败");
    }
}