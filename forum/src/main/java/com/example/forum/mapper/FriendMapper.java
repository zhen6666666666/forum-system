package com.example.forum.mapper;

import com.example.forum.entity.FriendApply;
import com.example.forum.entity.UserFriend;
import com.example.forum.dto.FriendVO;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface FriendMapper {

    // 1. 查询当前用户的所有好友列表（联表查询 user 表获取用户名和头像）
    @Select("SELECT u.id, u.uid, COALESCE(f.remark, u.username) AS username, u.avatar, f.remark " +
            "FROM user_friend f " +
            "JOIN user u ON f.friend_id = u.id " +
            "WHERE f.user_id = #{userId}")
    List<FriendVO> selectFriendList(@Param("userId") Long userId);

    // 2. 检查两者是否已经是好友
    @Select("SELECT COUNT(*) FROM user_friend WHERE user_id = #{userId} AND friend_id = #{friendId}")
    int countFriendship(@Param("userId") Long userId, @Param("friendId") Long friendId);

    // 3. 插入好友关系（单条记录）
    @Insert("INSERT INTO user_friend (user_id, friend_id, create_time) VALUES (#{userId}, #{friendId}, NOW())")
    int insertFriend(@Param("userId") Long userId, @Param("friendId") Long friendId);

    // 4. 删除好友（双向删除）
    @Delete("DELETE FROM user_friend WHERE (user_id = #{userId} AND friend_id = #{friendId}) " +
            "OR (user_id = #{friendId} AND friend_id = #{userId})")
    int deleteFriendship(@Param("userId") Long userId, @Param("friendId") Long friendId);

    // 5. 插入加好友申请
    @Insert("INSERT INTO friend_apply (from_user_id, to_user_id, reason, status, create_time) " +
            "VALUES (#{fromUserId}, #{toUserId}, #{reason}, 0, NOW())")
    int insertApply(FriendApply apply);

    // 6. 根据 ID 查询申请记录
    @Select("SELECT * FROM friend_apply WHERE id = #{applyId}")
    FriendApply selectApplyById(@Param("applyId") Long applyId);

    // 7. 更新申请状态
    @Update("UPDATE friend_apply SET status = #{status}, update_time = NOW() WHERE id = #{applyId}")
    int updateApplyStatus(@Param("applyId") Long applyId, @Param("status") Integer status);

    // 8. 查询收到的待处理好友申请列表
    @Select("SELECT fa.*, u.username AS fromUsername, u.avatar AS fromAvatar " +
            "FROM friend_apply fa JOIN user u ON fa.from_user_id = u.id " +
            "WHERE fa.to_user_id = #{userId} AND fa.status = 0 ORDER BY fa.create_time DESC")
    List<FriendApply> selectPendingApplies(@Param("userId") Long userId);
}