package com.example.forum.mapper;

import com.example.forum.entity.User;
import com.example.forum.entity.UserFollow;
import org.apache.ibatis.annotations.*;
import java.util.List;
import java.util.Set;

@Mapper
public interface UserFollowMapper {

    // 1. 查询是否已关注 (返回 1 为已关注，0 为未关注)
    @Select("SELECT COUNT(*) FROM user_follow WHERE user_id = #{userId} AND follow_user_id = #{followUserId}")
    int countFollow(@Param("userId") Long userId, @Param("followUserId") Long followUserId);

    // 2. 添加关注
    @Insert("INSERT INTO user_follow(user_id, follow_user_id, create_time) VALUES(#{userId}, #{followUserId}, NOW())")
    int insertFollow(@Param("userId") Long userId, @Param("followUserId") Long followUserId);

    // 3. 取消关注
    @Delete("DELETE FROM user_follow WHERE user_id = #{userId} AND follow_user_id = #{followUserId}")
    int deleteFollow(@Param("userId") Long userId, @Param("followUserId") Long followUserId);

    // 4. 查询某人的“关注列表”（联表查询关注的用户信息）
    @Select("SELECT u.id, u.uid, u.username, u.avatar, u.role FROM user u " +
            "JOIN user_follow uf ON u.id = uf.follow_user_id " +
            "WHERE uf.user_id = #{userId} ORDER BY uf.create_time DESC")
    List<User> selectFollowingList(@Param("userId") Long userId);

    // 5. 查询某人的“粉丝列表”（联表查询关注该用户的人信息）
    @Select("SELECT u.id, u.uid, u.username, u.avatar, u.role FROM user u " +
            "JOIN user_follow uf ON u.id = uf.user_id " +
            "WHERE uf.follow_user_id = #{followUserId} ORDER BY uf.create_time DESC")
    List<User> selectFollowerList(@Param("followUserId") Long followUserId);

    // 6. 统计关注数
    @Select("SELECT COUNT(*) FROM user_follow WHERE user_id = #{userId}")
    int countFollowing(@Param("userId") Long userId);

    // 7. 统计粉丝数
    @Select("SELECT COUNT(*) FROM user_follow WHERE follow_user_id = #{userId}")
    int countFollowers(@Param("userId") Long userId);

    // 查询当前用户(userId)已经关注的所有被关注者(follow_user_id)的 ID 集合
    @Select("SELECT follow_user_id FROM user_follow WHERE user_id = #{userId}")
    Set<Long> selectFollowedUserIdsByUserId(@Param("userId") Long userId);

    // 查询关注了当前用户(userId)的所有粉丝(user_id)的 ID 集合（用于判断互相关注/回关）
    @Select("SELECT user_id FROM user_follow WHERE follow_user_id = #{userId}")
    Set<Long> selectFollowerUserIdsByUserId(@Param("userId") Long userId);
}