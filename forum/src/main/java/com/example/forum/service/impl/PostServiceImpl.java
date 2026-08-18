package com.example.forum.service.impl;

import com.example.forum.dto.PostHotVo;
import com.example.forum.entity.Post;
import com.example.forum.entity.PostFavorite;
import com.example.forum.entity.PostLike;
import com.example.forum.entity.User;
import com.example.forum.mapper.*;
import com.example.forum.service.PostService;
import com.example.forum.utils.UserContext;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

@Service
public class PostServiceImpl implements PostService {

    @Resource
    private PostMapper postMapper;

    @Resource
    private PostLikeMapper postLikeMapper;

    @Resource
    private PostFavoriteMapper postFavoriteMapper;

    @Resource
    private BoardMapper boardMapper;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private UserMapper userMapper;

    // 定义 Redis 中排行的 Key
    private static final String HOT_POST_KEY = "post:hot:ranking";

    @Override
    public Post publishPost(Post post) {
        // 自动从拦截器获取发帖人的 userId，防止前端漏传
        Long userId = UserContext.getUserId();
        post.setUserId(userId);

        String textToCheck = post.getTitle() + post.getContent();
        if (textToCheck.contains("违规词") || textToCheck.contains("不健康")) {
            throw new RuntimeException("发布失败：内容含有敏感或违规词汇，未通过初筛！");
        }
        post.setStatus(0); // 默认待审核
        postMapper.insertPost(post);
        return post;
    }

    @Override
    public boolean auditPost(Long postId, Integer status, String rejectReason) {
        if (status != 1 && status != 2) {
            throw new IllegalArgumentException("非法的审核状态");
        }
        if (status == 2 && (rejectReason == null || rejectReason.trim().isEmpty())) {
            throw new IllegalArgumentException("驳回帖子必须填写驳回理由");
        }

        // 执行审核状态更新
        int rows = postMapper.updateStatus(postId, status, rejectReason);

        // 如果审核成功且状态为“通过”(1)
        if (rows > 0 && status == 1) {
            // 打入 Redis 热度排行榜
            stringRedisTemplate.opsForZSet().incrementScore(HOT_POST_KEY, postId.toString(), 10.0);

            // 💡 联动板块：审核通过后，获取该帖子所属的 boardId，让板块的 post_count 递增 +1
            Post post = postMapper.selectById(postId);
            if (post != null && post.getBoardId() != null) {
                boardMapper.incrementPostCount(post.getBoardId());
            }
        }

        return rows > 0;
    }

    @Override
    public Post getPostById(Long id) {
        return postMapper.selectById(id);
    }

    @Override
    public List<Post> getApprovedPostsByBoard(Long boardId) {
        // 1. 获取当前登录用户 ID（支持游客未登录，避免抛错）
        Long currentUserId = null;
        try {
            currentUserId = UserContext.getUserId();
        } catch (Exception e) {
            // 未登录保持 null
        }

        // 2. 传入 currentUserId 进行黑名单过滤查询
        List<Post> posts = postMapper.selectApprovedByBoard(boardId, currentUserId);

        // 3. 已登录用户判断点赞和收藏状态
        if (currentUserId != null) {
            for (Post post : posts) {
                int likedCount = postLikeMapper.checkLiked(currentUserId, post.getId());
                post.setIsLiked(likedCount > 0);

                int favoritedCount = postFavoriteMapper.checkFavorited(currentUserId, post.getId());
                post.setIsFavorited(favoritedCount > 0);
            }
        }

        return posts;
    }

    @Override
    public List<PostHotVo> getHotPostRanking() {
        return postMapper.selectTop10ByLikes();
    }

    @Transactional
    @Override
    public boolean toggleLike(Long postId) {
        Long userId = UserContext.getUserId();

        int count = postLikeMapper.checkLiked(userId, postId);

        if (count > 0) {
            postLikeMapper.deleteLike(userId, postId);
            postMapper.decrementLikeCount(postId);
            return false;
        } else {
            PostLike postLike = new PostLike();
            postLike.setUserId(userId);
            postLike.setPostId(postId);
            postLikeMapper.insertLike(postLike);
            postMapper.incrementLikeCount(postId);
            return true;
        }
    }

    @Override
    public Post getById(Long id) {
        Post post = postMapper.selectById(id);
        if (post != null) {
            Long userId = null;
            try {
                userId = UserContext.getUserId();
                // 埋点记录历史
                postMapper.insertOrUpdateHistory(userId, id);
            } catch (Exception e) {
                // 游客访问不记录
            }

            if (userId != null) {
                post.setIsLiked(postLikeMapper.checkLiked(userId, post.getId()) > 0);
                post.setIsFavorited(postFavoriteMapper.checkFavorited(userId, post.getId()) > 0);
            }
        }
        return post;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleFavorite(Long postId) {
        Long userId = UserContext.getUserId();

        int count = postFavoriteMapper.checkFavorited(userId, postId);

        if (count > 0) {
            postFavoriteMapper.deleteFavorite(userId, postId);
            postMapper.decrementFavoriteCount(postId);
            return false;
        } else {
            PostFavorite favorite = new PostFavorite();
            favorite.setUserId(userId);
            favorite.setPostId(postId);
            postFavoriteMapper.insertFavorite(favorite);
            postMapper.incrementFavoriteCount(postId);
            return true;
        }
    }

    @Override
    public List<Post> getMyPosts() {
        return postMapper.selectMyPosts(UserContext.getUserId());
    }

    @Override
    public List<Post> getMyLikes() {
        return postMapper.selectMyLikes(UserContext.getUserId());
    }

    @Override
    public List<Post> getMyFavorites() {
        return postMapper.selectMyFavorites(UserContext.getUserId());
    }

    @Override
    public List<Post> getMyHistory() {
        return postMapper.selectMyHistory(UserContext.getUserId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deletePost(Long postId) {
        Long currentUserId = UserContext.getUserId();

        Post post = postMapper.selectById(postId);
        if (post == null) {
            throw new RuntimeException("帖子不存在或已被删除！");
        }

        User currentUser = userMapper.selectById(currentUserId);
        boolean isAdmin = currentUser != null && currentUser.getRole() != null &&
                ("ADMIN".equalsIgnoreCase(String.valueOf(currentUser.getRole())) || "1".equals(String.valueOf(currentUser.getRole())));

        if (!isAdmin && !post.getUserId().equals(currentUserId)) {
            throw new RuntimeException("无权删除他人的帖子！");
        }

        int rows = postMapper.deleteById(postId);

        if (rows > 0 && post.getBoardId() != null && Integer.valueOf(1).equals(post.getStatus())) {
            boardMapper.decrementPostCount(post.getBoardId());
        }

        return rows > 0;
    }

    @Override
    public List<Post> getPostsByUserId(Long userId) {
        // 尝试获取当前登录人 ID
        Long currentUserId = null;
        try {
            currentUserId = UserContext.getUserId();
        } catch (Exception e) {
            // 游客访问保持 null
        }


        if (userId == null) {
            // 1. 首页大厅：查询全站已通过审核的帖子（融入双向黑名单过滤）
            return postMapper.selectApprovedPosts(currentUserId);
        } else {
            // 2. 个人主页：只查询该用户已通过审核的帖子（若存在黑名单关系直接查不出）
            return postMapper.selectApprovedPostsByUserId(userId, currentUserId);
        }
    }

    @Override
    public void deleteHistory(Long userId, Long postId) {
        postMapper.deleteHistory(userId, postId);
    }

    @Override
    public List<Post> getAuditPosts(Integer type) {
        Long currentUserId = UserContext.getUserId();
        User currentUser = userMapper.selectById(currentUserId);
        boolean isAdmin = currentUser != null && currentUser.getRole() != null &&
                ("1".equals(String.valueOf(currentUser.getRole())) || "ADMIN".equalsIgnoreCase(String.valueOf(currentUser.getRole())));

        if (!isAdmin) {
            throw new RuntimeException("无权限：仅管理员可查看审核列表！");
        }

        return (type != null && type == 0) ? postMapper.selectPendingPosts() : postMapper.selectAuditedPosts();
    }

    @Override
    public boolean updatePost(Post post) {
        Long userId = UserContext.getUserId();

        Post oldPost = postMapper.selectById(post.getId());
        if (oldPost == null) {
            throw new RuntimeException("帖子不存在或已被删除！");
        }

        if (!oldPost.getUserId().equals(userId)) {
            throw new RuntimeException("无权修改他人的帖子！");
        }

        String textToCheck = post.getTitle() + post.getContent();
        if (textToCheck.contains("违规词") || textToCheck.contains("不健康")) {
            throw new RuntimeException("修改失败：内容含有敏感词汇，未通过初筛！");
        }

        post.setUserId(userId);
        return postMapper.updatePost(post) > 0;
    }
}