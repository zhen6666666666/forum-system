package com.example.forum.mapper;

import com.example.forum.entity.Comment;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface CommentMapper {

    // 插入新评论
    @Insert("INSERT INTO comment (post_id, user_id, content, parent_id, target_user_id, target_username, create_time) " +
            "VALUES (#{postId}, #{userId}, #{content}, #{parentId}, #{targetUserId}, #{targetUsername}, NOW())")
    int insertComment(Comment comment);

    // 查询指定帖子的所有评论
    @Select("SELECT c.id, c.post_id AS postId, c.user_id AS userId, c.content, " +
            "c.create_time AS createTime, c.parent_id AS parentId, " +
            "c.target_user_id AS targetUserId, c.target_username AS targetUsername, " +
            "IFNULL(c.like_count, 0) AS likeCount, " +
            "u.username AS username, u.avatar AS avatar " +
            "FROM comment c " +
            "LEFT JOIN user u ON c.user_id = u.id " +
            "WHERE c.post_id = #{postId} " +
            "ORDER BY c.create_time ASC")
    List<Comment> selectByPostId(Long postId);

    // 根据ID查询单条评论
    @Select("SELECT id, post_id AS postId, user_id AS userId, content, parent_id AS parentId FROM comment WHERE id = #{id}")
    Comment selectById(Long id);

    // 删除单条评论（及其子回复）
    @Delete("DELETE FROM comment WHERE id = #{id} OR parent_id = #{id}")
    int deleteById(Long id);

    // 检查用户是否已赞某评论
    @Select("SELECT COUNT(1) FROM comment_like WHERE comment_id = #{commentId} AND user_id = #{userId}")
    int checkIsLiked(@Param("commentId") Long commentId, @Param("userId") Long userId);

    // 查出当前用户在该帖子下点赞过的所有评论 ID 列表
    @Select("SELECT comment_id FROM comment_like WHERE user_id = #{userId}")
    List<Long> selectLikedCommentIdsByUserId(Long userId);

    // 添加点赞记录
    @Insert("INSERT INTO comment_like (comment_id, user_id) VALUES (#{commentId}, #{userId})")
    int insertLike(@Param("commentId") Long commentId, @Param("userId") Long userId);

    // 取消点赞记录
    @Delete("DELETE FROM comment_like WHERE comment_id = #{commentId} AND user_id = #{userId}")
    int deleteLike(@Param("commentId") Long commentId, @Param("userId") Long userId);

    // 更新评论点赞数 (offset 为 +1 或 -1)
    @Update("UPDATE comment SET like_count = IFNULL(like_count, 0) + #{offset} WHERE id = #{commentId}")
    int updateLikeCount(@Param("commentId") Long commentId, @Param("offset") int offset);
}