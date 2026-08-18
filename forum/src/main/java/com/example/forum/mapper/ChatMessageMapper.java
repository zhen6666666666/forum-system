package com.example.forum.mapper;

import com.example.forum.entity.ChatMessage;
import com.example.forum.entity.ChatSession;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface ChatMessageMapper {

    // 插入新消息
    @Insert("INSERT INTO chat_message (from_user_id, to_user_id, group_id, content, type, msg_type, file_name, create_time) " +
            "VALUES (#{fromUserId}, #{toUserId}, #{groupId}, #{content}, #{type}, #{msgType}, #{fileName}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertMessage(ChatMessage message);

    // 查询最新的一条私聊消息
    @Select("SELECT m.* FROM chat_message m " +
            "LEFT JOIN chat_session s ON s.user_id = #{currentUserId} AND s.target_user_id = #{targetUserId} " +
            "WHERE ((m.from_user_id = #{currentUserId} AND m.to_user_id = #{targetUserId}) " +
            "   OR (m.from_user_id = #{targetUserId} AND m.to_user_id = #{currentUserId})) " +
            "  AND (s.clear_time IS NULL OR m.create_time > s.clear_time) " +
            "ORDER BY m.create_time DESC LIMIT 1")
    ChatMessage selectLastMessage(@Param("currentUserId") Long currentUserId, @Param("targetUserId") Long targetUserId);

    // 获取历史记录
    @Select("SELECT DISTINCT m.*, u.username AS from_username, u.avatar AS from_avatar FROM chat_message m " +
            "LEFT JOIN user u ON m.from_user_id = u.id " +
            "LEFT JOIN chat_session s ON s.user_id = #{currentUserId} AND s.target_user_id = #{targetUserId} " +
            "WHERE ((m.from_user_id = #{currentUserId} AND m.to_user_id = #{targetUserId}) " +
            "   OR (m.from_user_id = #{targetUserId} AND m.to_user_id = #{currentUserId})) " +
            "  AND (s.clear_time IS NULL OR m.create_time > s.clear_time) " +
            "ORDER BY m.create_time ASC")
    List<ChatMessage> selectHistory(@Param("currentUserId") Long currentUserId, @Param("targetUserId") Long targetUserId);

    // 清空聊天记录
    @Update("UPDATE chat_session SET clear_time = NOW() " +
            "WHERE user_id = #{currentUserId} AND target_user_id = #{targetUserId}")
    int clearUserHistory(@Param("currentUserId") Long currentUserId, @Param("targetUserId") Long targetUserId);

    // 刷新/建立双方的会话记录
    @Insert("INSERT INTO chat_session (user_id, target_user_id, update_time) VALUES " +
            "(#{userId1}, #{userId2}, NOW()), (#{userId2}, #{userId1}, NOW()) " +
            "ON DUPLICATE KEY UPDATE update_time = NOW()")
    int touchSession(@Param("userId1") Long userId1, @Param("userId2") Long userId2);

    // 从 chat_session 表获取联系人列表
    @Select("SELECT target_user_id FROM chat_session WHERE user_id = #{userId} ORDER BY update_time DESC")
    List<Long> selectContactUserIds(Long userId);

    // 刷新群会话节点
    @Insert("INSERT INTO chat_session (user_id, group_id, update_time) VALUES " +
            "(#{userId}, #{groupId}, NOW()) " +
            "ON DUPLICATE KEY UPDATE update_time = NOW()")
    int touchGroupSession(@Param("userId") Long userId, @Param("groupId") Long groupId);

    // 查询群聊历史消息
    @Select("SELECT DISTINCT m.*, u.username AS from_username, u.avatar AS from_avatar FROM chat_message m " +
            "LEFT JOIN user u ON m.from_user_id = u.id " +
            "LEFT JOIN chat_session s ON s.user_id = #{userId} AND s.group_id = #{groupId} " +
            "WHERE m.type = 2 AND m.group_id = #{groupId} " +
            "  AND (s.clear_time IS NULL OR m.create_time > s.clear_time) " +
            "ORDER BY m.create_time ASC")
    List<ChatMessage> selectGroupHistory(@Param("userId") Long userId, @Param("groupId") Long groupId);

    // 获取群聊最新的一条消息
    @Select("SELECT m.* FROM chat_message m " +
            "LEFT JOIN chat_session s ON s.user_id = #{userId} AND s.group_id = #{groupId} " +
            "WHERE m.type = 2 AND m.group_id = #{groupId} " +
            "  AND (s.clear_time IS NULL OR m.create_time > s.clear_time) " +
            "ORDER BY m.create_time DESC LIMIT 1")
    ChatMessage selectLastGroupMessage(@Param("userId") Long userId, @Param("groupId") Long groupId);

    // 更新当前用户在特定群聊里的 clear_time
    @Update("UPDATE chat_session SET clear_time = NOW() " +
            "WHERE user_id = #{currentUserId} AND group_id = #{groupId}")
    int clearUserGroupHistory(@Param("currentUserId") Long currentUserId, @Param("groupId") Long groupId);

    // 更新私聊置顶状态
    @Update("UPDATE chat_session SET is_pinned = #{isPinned} WHERE user_id = #{userId} AND target_user_id = #{targetUserId}")
    int updatePrivatePin(@Param("userId") Long userId, @Param("targetUserId") Long targetUserId, @Param("isPinned") Integer isPinned);

    // 更新群聊置顶状态
    @Update("UPDATE chat_session SET is_pinned = #{isPinned} WHERE user_id = #{userId} AND group_id = #{groupId}")
    int updateGroupPin(@Param("userId") Long userId, @Param("groupId") Long groupId, @Param("isPinned") Integer isPinned);

    // 查询当前会话是否被置顶
    @Select("SELECT COALESCE(is_pinned, 0) FROM chat_session WHERE user_id = #{userId} AND " +
            "((target_user_id IS NOT NULL AND target_user_id = #{targetUserId}) OR (group_id IS NOT NULL AND group_id = #{groupId})) LIMIT 1")
    Integer selectPinStatus(@Param("userId") Long userId, @Param("targetUserId") Long targetUserId, @Param("groupId") Long groupId);

    // 会话列表
    @Select("SELECT * FROM chat_session WHERE user_id = #{userId} ORDER BY is_pinned DESC, update_time DESC")
    List<ChatSession> selectSessionsByUserId(Long userId);

    // 未读消息与免打扰逻辑

    // 1. 查询私聊未读消息数
    @Select("SELECT COUNT(*) FROM chat_message m " +
            "LEFT JOIN chat_session s ON s.user_id = #{userId} AND s.target_user_id = #{targetUserId} " +
            "WHERE m.from_user_id = #{targetUserId} AND m.to_user_id = #{userId} " +
            "  AND (s.clear_time IS NULL OR m.create_time > s.clear_time) " +
            "  AND (s.last_read_time IS NULL OR m.create_time > s.last_read_time)")
    int countPrivateUnread(@Param("userId") Long userId, @Param("targetUserId") Long targetUserId);

    // 2. 查询群聊未读消息数
    @Select("SELECT COUNT(*) FROM chat_message m " +
            "LEFT JOIN chat_session s ON s.user_id = #{userId} AND s.group_id = #{groupId} " +
            "WHERE m.type = 2 AND m.group_id = #{groupId} AND m.from_user_id != #{userId} " +
            "  AND (s.clear_time IS NULL OR m.create_time > s.clear_time) " +
            "  AND (s.last_read_time IS NULL OR m.create_time > s.last_read_time)")
    int countGroupUnread(@Param("userId") Long userId, @Param("groupId") Long groupId);

    // 3. 更新私聊已读时间
    @Update("UPDATE chat_session SET last_read_time = NOW() WHERE user_id = #{userId} AND target_user_id = #{targetUserId}")
    int updatePrivateReadTime(@Param("userId") Long userId, @Param("targetUserId") Long targetUserId);

    // 4. 更新群聊已读时间
    @Update("UPDATE chat_session SET last_read_time = NOW() WHERE user_id = #{userId} AND group_id = #{groupId}")
    int updateGroupReadTime(@Param("userId") Long userId, @Param("groupId") Long groupId);

    // 5. 更新私聊免打扰状态
    @Update("UPDATE chat_session SET is_muted = #{isMuted} WHERE user_id = #{userId} AND target_user_id = #{targetUserId}")
    int updatePrivateMute(@Param("userId") Long userId, @Param("targetUserId") Long targetUserId, @Param("isMuted") Integer isMuted);

    // 6. 更新群聊免打扰状态
    @Update("UPDATE chat_session SET is_muted = #{isMuted} WHERE user_id = #{userId} AND group_id = #{groupId}")
    int updateGroupMute(@Param("userId") Long userId, @Param("groupId") Long groupId, @Param("isMuted") Integer isMuted);

    // 7. 查询免打扰状态
    @Select("SELECT COALESCE(is_muted, 0) FROM chat_session WHERE user_id = #{userId} AND " +
            "((target_user_id IS NOT NULL AND target_user_id = #{targetUserId}) OR (group_id IS NOT NULL AND group_id = #{groupId})) LIMIT 1")
    Integer selectMuteStatus(@Param("userId") Long userId, @Param("targetUserId") Long targetUserId, @Param("groupId") Long groupId);
}