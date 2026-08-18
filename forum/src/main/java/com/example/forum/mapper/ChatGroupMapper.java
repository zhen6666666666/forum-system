package com.example.forum.mapper;

import com.example.forum.entity.ChatGroup;
import com.example.forum.entity.ChatGroupMember;
import com.example.forum.entity.User;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface ChatGroupMapper {

    @Insert("INSERT INTO chat_group (name, owner_id, status, create_time) " +
            "VALUES (#{name}, #{ownerId}, 0, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertGroup(ChatGroup group);

    @Insert("INSERT INTO chat_group_member (group_id, user_id, status, join_time) " +
            "VALUES (#{groupId}, #{userId}, #{status}, NOW())")
    int insertMember(@Param("groupId") Long groupId, @Param("userId") Long userId, @Param("status") Integer status);

    @Update("UPDATE chat_group_member SET status = #{status} WHERE group_id = #{groupId} AND user_id = #{userId}")
    int updateMemberStatus(@Param("groupId") Long groupId, @Param("userId") Long userId, @Param("status") Integer status);

    @Update("UPDATE chat_group SET status = #{status} WHERE id = #{groupId}")
    int updateGroupStatus(@Param("groupId") Long groupId, @Param("status") Integer status);

    // 查询群组内已同意邀请的人数
    @Select("SELECT COUNT(*) FROM chat_group_member WHERE group_id = #{groupId} AND status = 1")
    int countAgreedMembers(Long groupId);

    // 获取当前用户受邀待确认的群列表
    @Select("SELECT g.id AS groupId, g.name AS groupName, u.username AS ownerName " +
            "FROM chat_group_member m " +
            "JOIN chat_group g ON m.group_id = g.id " +
            "JOIN user u ON g.owner_id = u.id " +
            "WHERE m.user_id = #{userId} AND m.status = 0 AND g.status != 2")
    List<Map<String, Object>> selectPendingInvitations(Long userId);

    // 获取群组内所有已同意的成员 ID
    @Select("SELECT user_id FROM chat_group_member WHERE group_id = #{groupId} AND status = 1")
    List<Long> selectGroupMemberIds(Long groupId);

    @Select("SELECT * FROM chat_group WHERE id = #{groupId}")
    ChatGroup selectById(Long groupId);

    @Select("SELECT u.* FROM chat_group_member gm " +
            "LEFT JOIN user u ON gm.user_id = u.id " +
            "WHERE gm.group_id = #{groupId} AND gm.status = 1")
    List<User> selectGroupMembersWithInfo(@Param("groupId") Long groupId);

    // 查询指定用户在群组内的成员记录
    @Select("SELECT * FROM chat_group_member WHERE group_id = #{groupId} AND user_id = #{userId}")
    ChatGroupMember selectMember(@Param("groupId") Long groupId, @Param("userId") Long userId);

    // 查询发起群聊可选的候选联系人
    @Select("SELECT u.id, u.username, u.avatar " +
            "FROM user u " +
            "WHERE u.id != #{currentUserId} " +
            "  AND u.id IN (" +
            "      SELECT friend_id FROM user_friend WHERE user_id = #{currentUserId} " +
            "      UNION " +
            "      SELECT user_id FROM user_friend WHERE friend_id = #{currentUserId} " +
            "      UNION " +
            "      SELECT target_user_id FROM chat_session WHERE user_id = #{currentUserId} AND target_user_id IS NOT NULL " +
            "      UNION " +
            "      SELECT cgm2.user_id " +
            "      FROM chat_group_member cgm1 " +
            "      JOIN chat_group_member cgm2 ON cgm1.group_id = cgm2.group_id " +
            "      WHERE cgm1.user_id = #{currentUserId} AND cgm2.user_id != #{currentUserId} " +
            "        AND cgm1.status = 1 AND cgm2.status = 1" +
            "  )")
    List<User> selectCandidateContacts(@Param("currentUserId") Long currentUserId);
}