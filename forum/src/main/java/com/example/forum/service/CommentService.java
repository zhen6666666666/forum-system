package com.example.forum.service;

import com.example.forum.entity.Comment;
import java.util.List;

public interface CommentService {
    void addComment(Comment comment);

    List<Comment> getCommentsByPostId(Long postId, String sort);

    // 点赞/取消点赞，返回最新的点赞状态 (true:已赞, false:未赞)
    boolean toggleLikeComment(Long commentId);

    // 删除评论（内部做权限校验）
    void deleteComment(Long commentId);
}