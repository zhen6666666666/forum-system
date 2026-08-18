package com.example.forum.mapper;

import com.example.forum.entity.PostLike;
import org.apache.ibatis.annotations.*;

@Mapper
public interface PostLikeMapper {

    // 检查用户是否对该帖子点过赞
    @Select("SELECT COUNT(*) FROM post_like WHERE user_id = #{userId} AND post_id = #{postId}")
    int checkLiked(@Param("userId") Long userId, @Param("postId") Long postId);

    // 插入点赞记录
    @Insert("INSERT INTO post_like(user_id, post_id) VALUES(#{userId}, #{postId})")
    int insertLike(PostLike postLike);

    // 删除点赞记录（取消赞）
    @Delete("DELETE FROM post_like WHERE user_id = #{userId} AND post_id = #{postId}")
    int deleteLike(@Param("userId") Long userId, @Param("postId") Long postId);
}