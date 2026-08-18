package com.example.forum.controller;

import com.example.forum.entity.Comment;
import com.example.forum.service.CommentService;
import com.example.forum.config.Result;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping("/comment")
public class CommentController {

    @Resource
    private CommentService commentService;

    /**
     * 发表评论
     */
    @PostMapping("/add")
    public Result addComment(@RequestBody Comment comment) {
        if (comment.getPostId() == null || comment.getContent() == null || comment.getContent().trim().isEmpty()) {
            return Result.error("参数缺失，postId 或评论内容不能为空");
        }
        commentService.addComment(comment);
        return Result.success("评论成功");
    }

    /**
     * 获取评论列表（支持按时间 time / 按热度 like 排序）
     */
    @GetMapping("/list")
    public Result<List<Comment>> listComments(
            @RequestParam Long postId,
            @RequestParam(required = false, defaultValue = "time") String sort) {
        if (postId == null) {
            return Result.error("帖子ID不能为空");
        }
        List<Comment> comments = commentService.getCommentsByPostId(postId, sort);
        return Result.success(comments);
    }

    /**
     * 评论点赞 / 取消点赞
     */
    @PostMapping("/like")
    public Result<Boolean> toggleLike(@RequestParam Long commentId) {
        if (commentId == null) {
            return Result.error("评论ID不能为空");
        }
        boolean isLiked = commentService.toggleLikeComment(commentId);
        return Result.success(isLiked);
    }

    /**
     * 删除评论
     */
    @PostMapping("/delete")
    public Result deleteComment(@RequestParam Long id) {
        if (id == null) {
            return Result.error("评论ID不能为空");
        }
        try {
            commentService.deleteComment(id);
            return Result.success("删除成功");
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}