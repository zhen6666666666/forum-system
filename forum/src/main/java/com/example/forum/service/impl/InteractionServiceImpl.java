package com.example.forum.service.impl;

import com.example.forum.entity.Interaction;
import com.example.forum.mapper.InteractionMapper;
import com.example.forum.mapper.PostMapper;
import com.example.forum.entity.Post;
import com.example.forum.service.InteractionService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.Resource;
import java.util.*;

@Service
public class InteractionServiceImpl implements InteractionService {

    @Resource
    private InteractionMapper interactionMapper;

    @Resource
    private PostMapper postMapper;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    // 定义 Redis ZSET 的 Key
    private static final String LIKE_LEADERBOARD_KEY = "rank:post:like";
    private static final String FAVORITE_LEADERBOARD_KEY = "rank:post:favorite";

    @Override
    @Transactional(rollbackFor = Exception.class) // 涉及MySQL和Redis，加事务保证一致性
    public boolean doInteraction(Long userId, Long postId, Integer type, boolean isAction) {
        String redisKey = (type == 1) ? LIKE_LEADERBOARD_KEY : FAVORITE_LEADERBOARD_KEY;
        int exists = interactionMapper.checkExists(userId, postId, type);

        if (isAction) {
            // 执行点赞/收藏
            if (exists > 0) {
                throw new RuntimeException("请勿重复操作");
            }
            Interaction interaction = new Interaction();
            interaction.setUserId(userId);
            interaction.setPostId(postId);
            interaction.setType(type);
            interactionMapper.insertInteraction(interaction);

            // Redis ZSET 对应的帖子分数 + 1
            stringRedisTemplate.opsForZSet().incrementScore(redisKey, postId.toString(), 1);
        } else {
            // 执行取消点赞/收藏
            if (exists == 0) {
                throw new RuntimeException("尚未操作过，无法取消");
            }
            interactionMapper.deleteInteraction(userId, postId, type);

            // Redis ZSET 对应的帖子分数 - 1
            stringRedisTemplate.opsForZSet().incrementScore(redisKey, postId.toString(), -1);
        }
        return true;
    }

    @Override
    public List<Map<String, Object>> getLeaderboard(Integer type, int topN) {
        String redisKey = (type == 1) ? LIKE_LEADERBOARD_KEY : FAVORITE_LEADERBOARD_KEY;

        // 从 Redis 中逆序（从大到小）拉取前 topN 名的帖子 ID 和分数
        Set<ZSetOperations.TypedTuple<String>> typedTuples =
                stringRedisTemplate.opsForZSet().reverseRangeWithScores(redisKey, 0, topN - 1);

        List<Map<String, Object>> result = new ArrayList<>();
        if (typedTuples == null || typedTuples.isEmpty()) {
            return result;
        }

        for (ZSetOperations.TypedTuple<String> tuple : typedTuples) {
            Long postId = Long.valueOf(tuple.getValue());
            Double score = tuple.getScore();

            // 根据 ID 去数据库查出帖子标题等基本信息展示在排行榜上
            Post post = postMapper.selectById(postId);
            if (post != null && post.getStatus() == 1) { // 只有审核通过的才进榜
                Map<String, Object> map = new HashMap<>();
                map.put("postId", postId);
                map.put("title", post.getTitle());
                map.put("score", score.intValue()); // 赞数或收藏数
                result.add(map);
            }
        }
        return result;
    }
}