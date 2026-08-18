package com.example.forum.mapper;

import com.example.forum.entity.Interaction;
import org.apache.ibatis.annotations.*;

@Mapper
public interface InteractionMapper {

    // 1. 检查是否已经操作过
    @Select("SELECT COUNT(*) FROM interaction WHERE user_id = #{userId} AND post_id = #{postId} AND type = #{type}")
    int checkExists(@Param("userId") Long userId, @Param("postId") Long postId, @Param("type") Integer type);

    // 2. 插入操作记录
    @Insert("INSERT INTO interaction (user_id, post_id, type) VALUES (#{userId}, #{postId}, #{type})")
    int insertInteraction(Interaction interaction);

    // 3. 删除操作记录（取消点赞/收藏）
    @Delete("DELETE FROM interaction WHERE user_id = #{userId} AND post_id = #{postId} AND type = #{type}")
    int deleteInteraction(@Param("userId") Long userId, @Param("postId") Long postId, @Param("type") Integer type);
}