package com.example.forum.service;

import java.util.List;
import java.util.Map;

public interface InteractionService {
    // 点赞或收藏操作（isAction为true表示点赞/收藏，false表示取消）
    boolean doInteraction(Long userId, Long postId, Integer type, boolean isAction);

    // 获取排行榜（type: 1-点赞榜，2-收藏榜）
    List<Map<String, Object>> getLeaderboard(Integer type, int topN);
}