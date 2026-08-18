package com.example.forum.service.impl;

import com.example.forum.entity.Comment;
import com.example.forum.entity.Post;
import com.example.forum.entity.User;
import com.example.forum.mapper.CommentMapper;
import com.example.forum.mapper.PostMapper;
import com.example.forum.mapper.UserMapper;
import com.example.forum.service.CommentService;
import com.example.forum.utils.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CommentServiceImpl implements CommentService {

    @Resource
    private CommentMapper commentMapper;

    @Resource
    private PostMapper postMapper;

    @Resource
    private UserMapper userMapper;

    @Override
    public void addComment(Comment comment) {
        Long userId = UserContext.getUserId();
        comment.setUserId(userId);
        commentMapper.insertComment(comment);
    }

    @Override
    public List<Comment> getCommentsByPostId(Long postId, String sort) {
        // 1. 查出帖子详情，拿到发帖人ID
        Post post = postMapper.selectById(postId);
        Long postAuthorId = (post != null) ? post.getUserId() : null;

        // 2. 查出这篇帖子下的所有评论
        List<Comment> allComments = commentMapper.selectByPostId(postId);
        if (allComments == null || allComments.isEmpty()) {
            return new ArrayList<>();
        }

        // 3. 获取当前登录用户已点赞的评论列表（若未登录则跳过）
        Long currentUserId = UserContext.getUserId();
        Set<Long> likedCommentIds = new HashSet<>();
        if (currentUserId != null) {
            List<Long> likedIds = commentMapper.selectLikedCommentIdsByUserId(currentUserId);
            if (likedIds != null) {
                likedCommentIds.addAll(likedIds);
            }
        }

        // 4. 设置作者标识与当前用户点赞状态
        for (Comment ent : allComments) {
            if (postAuthorId != null) {
                ent.setIsAuthor(postAuthorId.equals(ent.getUserId()));
            }
            ent.setIsLiked(likedCommentIds.contains(ent.getId()));
        }

        // 5. 编排嵌套结构（按 ID 转 Map 找父级）
        Map<Long, Comment> commentMap = allComments.stream()
                .collect(Collectors.toMap(Comment::getId, c -> c));

        List<Comment> rootComments = new ArrayList<>();

        for (Comment comment : allComments) {
            if (comment.getParentId() == null) {
                rootComments.add(comment);
            } else {
                Comment parent = commentMap.get(comment.getParentId());
                if (parent != null) {
                    if (parent.getReplyList() == null) {
                        parent.setReplyList(new ArrayList<>());
                    }
                    parent.getReplyList().add(comment);
                }
            }
        }

        // 6. 根据排序参数对【一级评论】进行排序（二级回复维持默认时间顺序）
        if ("like".equalsIgnoreCase(sort)) {
            // 按点赞数降序；若点赞数相同，按创建时间降序
            rootComments.sort((a, b) -> {
                int compareLike = Integer.compare(
                        b.getLikeCount() != null ? b.getLikeCount() : 0,
                        a.getLikeCount() != null ? a.getLikeCount() : 0
                );
                if (compareLike != 0) return compareLike;
                return b.getCreateTime().compareTo(a.getCreateTime());
            });
        } else {
            // 按时间降序排序（最新的评论在前）
            rootComments.sort((a, b) -> b.getCreateTime().compareTo(a.getCreateTime()));
        }

        return rootComments;
    }

    @Override
    @Transactional
    public boolean toggleLikeComment(Long commentId) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new RuntimeException("请先登录");
        }

        // 判断当前用户是否已点赞
        int count = commentMapper.checkIsLiked(commentId, userId);
        if (count > 0) {
            // 已赞 -> 取消点赞
            commentMapper.deleteLike(commentId, userId);
            commentMapper.updateLikeCount(commentId, -1);
            return false;
        } else {
            // 未赞 -> 添加点赞
            commentMapper.insertLike(commentId, userId);
            commentMapper.updateLikeCount(commentId, 1);
            return true;
        }
    }

    @Override
    @Transactional
    public void deleteComment(Long commentId) {
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) {
            throw new RuntimeException("未登录，无权操作");
        }

        // 1. 查询待删除的评论
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new RuntimeException("评论不存在或已被删除");
        }

        // 2. 查询帖子信息，获取帖子作者ID
        Post post = postMapper.selectById(comment.getPostId());
        Long postAuthorId = (post != null) ? post.getUserId() : null;

        // 3. 查询当前用户的信息，判断是否是管理员
        User currentUser = userMapper.selectById(currentUserId);
        boolean isAdmin = currentUser != null &&
                ("1".equals(String.valueOf(currentUser.getRole())) ||
                        "ADMIN".equalsIgnoreCase(String.valueOf(currentUser.getRole())));

        // 4. 核心三方权限校验：
        // ① 评论发布者本人
        boolean isCommentOwner = currentUserId.equals(comment.getUserId());
        // ② 帖子作者
        boolean isPostAuthor = currentUserId.equals(postAuthorId);

        if (!isCommentOwner && !isPostAuthor && !isAdmin) {
            throw new RuntimeException("无权删除此评论");
        }

        // 5. 执行删除
        commentMapper.deleteById(commentId);
    }
}