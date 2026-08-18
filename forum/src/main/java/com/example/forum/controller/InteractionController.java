package com.example.forum.controller;

import com.example.forum.config.Result;
import com.example.forum.service.InteractionService;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/interaction")
public class InteractionController {

    @Resource
    private InteractionService interactionService;

    // 1. 点赞 / 取消点赞 接口
    @PostMapping("/like")
    public Result<String> like(@RequestBody Map<String, Object> params) {
        Long userId = Long.valueOf(params.get("userId").toString());
        Long postId = Long.valueOf(params.get("postId").toString());
        boolean isAction = (boolean) params.get("isAction"); // true点赞，false取消

        try {
            interactionService.doInteraction(userId, postId, 1, isAction);
            return Result.success(isAction ? "点赞成功" : "取消点赞成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 2. 收藏 / 取消收藏 接口
    @PostMapping("/favorite")
    public Result<String> favorite(@RequestBody Map<String, Object> params) {
        Long userId = Long.valueOf(params.get("userId").toString());
        Long postId = Long.valueOf(params.get("postId").toString());
        boolean isAction = (boolean) params.get("isAction"); // true收藏，false取消

        try {
            interactionService.doInteraction(userId, postId, 2, isAction);
            return Result.success(isAction ? "收藏成功" : "取消收藏成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 3. 获取排行榜（type: 1-点赞榜，2-收藏榜）
    @GetMapping("/leaderboard")
    public Result<List<Map<String, Object>>> leaderboard(@RequestParam Integer type, @RequestParam(defaultValue = "10") int topN) {
        List<Map<String, Object>> list = interactionService.getLeaderboard(type, topN);
        return Result.success(list);
    }
}