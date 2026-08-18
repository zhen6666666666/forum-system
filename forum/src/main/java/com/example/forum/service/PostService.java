package com.example.forum.service;

import com.example.forum.entity.Post;
import com.example.forum.mapper.PostMapper;

import java.util.List;

public interface PostService {
    // 发布帖子（包含安全初筛）
    Post publishPost(Post post);

    // 审核帖子（1-通过，2-驳回且必须有理由）
    boolean auditPost(Long postId, Integer status, String rejectReason);

    // 获取帖子详情
    Post getPostById(Long id);

    // 获取板块下已通过的帖子
    List<Post> getApprovedPostsByBoard(Long boardId);

    List<com.example.forum.dto.PostHotVo> getHotPostRanking();

    boolean toggleLike(Long postId);

    Post getById(Long id);

    boolean toggleFavorite(Long postId);

    List<Post> getMyPosts();
    List<Post> getMyLikes();
    List<Post> getMyFavorites();
    List<Post> getMyHistory();
    boolean deletePost(Long postId);
    List<Post> getPostsByUserId(Long userId);
    void deleteHistory(Long userId, Long postId);

    List<Post> getAuditPosts(Integer type);

    boolean updatePost(Post post);
}