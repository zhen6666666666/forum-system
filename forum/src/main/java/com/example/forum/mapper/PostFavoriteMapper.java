package com.example.forum.mapper;

import com.example.forum.entity.PostFavorite;
import org.apache.ibatis.annotations.*;

@Mapper
public interface PostFavoriteMapper {

    @Select("SELECT COUNT(*) FROM post_favorite WHERE user_id = #{userId} AND post_id = #{postId}")
    int checkFavorited(@Param("userId") Long userId, @Param("postId") Long postId);

    @Insert("INSERT INTO post_favorite(user_id, post_id) VALUES(#{userId}, #{postId})")
    int insertFavorite(PostFavorite postFavorite);

    @Delete("DELETE FROM post_favorite WHERE user_id = #{userId} AND post_id = #{postId}")
    int deleteFavorite(@Param("userId") Long userId, @Param("postId") Long postId);
}