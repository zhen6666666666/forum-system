package com.example.forum.controller;

import com.example.forum.config.Result;
import com.example.forum.entity.ChatGroup;
import com.example.forum.entity.ChatMessage;
import com.example.forum.entity.ChatSession;
import com.example.forum.entity.User;
import com.example.forum.mapper.BlacklistMapper;
import com.example.forum.mapper.ChatGroupMapper;
import com.example.forum.mapper.ChatMessageMapper;
import com.example.forum.mapper.UserMapper;
import com.example.forum.utils.UserContext;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.*;

@RestController
@RequestMapping("/chat")
public class ChatController {

    @Resource
    private ChatMessageMapper chatMessageMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private ChatGroupMapper chatGroupMapper;

    @Resource
    private BlacklistMapper blacklistMapper;

    /**
     * 获取当前用户的会话列表
     */
    @GetMapping("/contacts")
    public Result<List<Map<String, Object>>> getContacts() {
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) return Result.error("未登录或 Token 已过期");

        List<ChatSession> sessions = chatMessageMapper.selectSessionsByUserId(currentUserId);
        List<Map<String, Object>> resultList = new ArrayList<>();

        for (ChatSession session : sessions) {
            Map<String, Object> item = new HashMap<>();

            // 群聊会话
            if (session.getGroupId() != null) {
                ChatGroup group = chatGroupMapper.selectById(session.getGroupId());
                if (group == null || (group.getStatus() != null && group.getStatus() != 1)) {
                    continue;
                }

                ChatMessage lastMsg = chatMessageMapper.selectLastGroupMessage(currentUserId, session.getGroupId());
                int unreadCount = chatMessageMapper.countGroupUnread(currentUserId, session.getGroupId());

                item.put("groupId", group.getId());
                item.put("groupName", group.getName());
                item.put("lastMessage", lastMsg != null ? lastMsg.getContent() : "");
                item.put("lastMsgType", lastMsg != null ? lastMsg.getMsgType() : "text");
                item.put("lastTime", lastMsg != null ? lastMsg.getCreateTime() : session.getUpdateTime());
                item.put("isPinned", session.getIsPinned() != null && session.getIsPinned() == 1);
                item.put("isMuted", session.getIsMuted() != null && session.getIsMuted() == 1); // 是否免打扰
                item.put("unreadCount", unreadCount); // 未读消息数

                resultList.add(item);

                // 私聊会话
            } else if (session.getTargetUserId() != null) {
                User targetUser = userMapper.selectById(session.getTargetUserId());
                if (targetUser == null) continue;

                ChatMessage lastMsg = chatMessageMapper.selectLastMessage(currentUserId, session.getTargetUserId());
                int unreadCount = chatMessageMapper.countPrivateUnread(currentUserId, session.getTargetUserId());

                item.put("targetUserId", targetUser.getId());
                item.put("targetUsername", targetUser.getUsername());
                item.put("targetAvatar", targetUser.getAvatar());
                item.put("lastMessage", lastMsg != null ? lastMsg.getContent() : "");
                item.put("lastMsgType", lastMsg != null ? lastMsg.getMsgType() : "text");
                item.put("lastTime", lastMsg != null ? lastMsg.getCreateTime() : session.getUpdateTime());
                item.put("isPinned", session.getIsPinned() != null && session.getIsPinned() == 1);
                item.put("isMuted", session.getIsMuted() != null && session.getIsMuted() == 1); // 是否免打扰
                item.put("unreadCount", unreadCount); // 未读消息数

                resultList.add(item);
            }
        }

        return Result.success(resultList);
    }

    /**
     * 获取聊天历史记录
     */
    @GetMapping("/history")
    public Result<List<ChatMessage>> getHistory(
            @RequestParam(required = false) Long targetUserId,
            @RequestParam(required = false) Long groupId) {

        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) {
            return Result.error("未登录或 Token 已过期");
        }

        if (groupId != null) {
            // 自动标记群聊已读
            chatMessageMapper.updateGroupReadTime(currentUserId, groupId);
            List<ChatMessage> groupHistory = chatMessageMapper.selectGroupHistory(currentUserId, groupId);
            return Result.success(groupHistory);
        } else if (targetUserId != null) {
            // 自动标记私聊已读
            chatMessageMapper.updatePrivateReadTime(currentUserId, targetUserId);
            List<ChatMessage> privateHistory = chatMessageMapper.selectHistory(currentUserId, targetUserId);
            return Result.success(privateHistory);
        }

        return Result.error("缺少必要参数 targetUserId 或 groupId");
    }

    /**
     * 手动清空已读状态
     */
    @PostMapping("/read")
    public Result<String> markAsRead(
            @RequestParam(required = false) Long targetUserId,
            @RequestParam(required = false) Long groupId) {

        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) return Result.error("未登录");

        if (groupId != null) {
            chatMessageMapper.updateGroupReadTime(currentUserId, groupId);
        } else if (targetUserId != null) {
            chatMessageMapper.updatePrivateReadTime(currentUserId, targetUserId);
        } else {
            return Result.error("参数不正确");
        }
        return Result.success("已标记为已读");
    }

    /**
     * 获取底部导航栏的未读总数
     */
    @GetMapping("/unread-total")
    public Result<Map<String, Object>> getUnreadTotal() {
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) return Result.error("未登录");

        List<ChatSession> sessions = chatMessageMapper.selectSessionsByUserId(currentUserId);
        int totalUnread = 0;      // 总体未读数量（包含所有未读数）
        int unmutedUnread = 0;    // 未开启免打扰的未读消息数（用于弹窗提示或主角标）

        for (ChatSession session : sessions) {
            int count = 0;
            if (session.getGroupId() != null) {
                count = chatMessageMapper.countGroupUnread(currentUserId, session.getGroupId());
            } else if (session.getTargetUserId() != null) {
                count = chatMessageMapper.countPrivateUnread(currentUserId, session.getTargetUserId());
            }

            totalUnread += count;
            if (session.getIsMuted() == null || session.getIsMuted() == 0) {
                unmutedUnread += count;
            }
        }

        Map<String, Object> map = new HashMap<>();
        map.put("totalUnread", totalUnread);
        map.put("unmutedUnread", unmutedUnread);
        map.put("hasUnread", totalUnread > 0);

        return Result.success(map);
    }

    /**
     * 设置/取消免打扰接口
     */
    @PostMapping("/mute")
    public Result<String> toggleMute(
            @RequestParam(required = false) Long targetUserId,
            @RequestParam(required = false) Long groupId,
            @RequestParam Integer isMuted) {

        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) return Result.error("未登录");

        if (groupId != null) {
            chatMessageMapper.updateGroupMute(currentUserId, groupId, isMuted);
        } else if (targetUserId != null) {
            chatMessageMapper.updatePrivateMute(currentUserId, targetUserId, isMuted);
        } else {
            return Result.error("缺少必要参数");
        }
        return Result.success(isMuted == 1 ? "已开启免打扰" : "已关闭免打扰");
    }

    /**
     * 查询免打扰状态
     */
    @GetMapping("/mute-status")
    public Result<Boolean> getMuteStatus(
            @RequestParam(required = false) Long targetUserId,
            @RequestParam(required = false) Long groupId) {

        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) return Result.error("未登录");

        Integer isMuted = chatMessageMapper.selectMuteStatus(currentUserId, targetUserId, groupId);
        return Result.success(isMuted != null && isMuted == 1);
    }

    /**
     * 清空聊天记录
     */
    @PostMapping("/clear")
    public Result<String> clearHistory(
            @RequestParam(required = false) Long targetUserId,
            @RequestParam(required = false) Long groupId) {

        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) {
            return Result.error("未登录或 Token 已过期");
        }

        if (groupId != null) {
            chatMessageMapper.clearUserGroupHistory(currentUserId, groupId);
            return Result.success("群聊记录已清空");
        } else if (targetUserId != null) {
            chatMessageMapper.clearUserHistory(currentUserId, targetUserId);
            return Result.success("单聊记录已清空");
        }

        return Result.error("缺少必要参数 targetUserId 或 groupId");
    }

    /**
     * 确保/创建会话关系
     */
    @PostMapping("/touch-session")
    public Result<String> touchSession(@RequestParam Long targetUserId) {
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) return Result.error("未登录");

        if (blacklistMapper.checkAnyBlacklisted(currentUserId, targetUserId) > 0) {
            return Result.error("存在拉黑关系，无法发起对话");
        }

        chatMessageMapper.touchSession(currentUserId, targetUserId);
        return Result.success("会话已激活");
    }

    /**
     * 切换置顶状态接口
     */
    @PostMapping("/pin")
    public Result<String> togglePin(
            @RequestParam(required = false) Long targetUserId,
            @RequestParam(required = false) Long groupId,
            @RequestParam Integer isPinned) {

        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) return Result.error("未登录");

        if (groupId != null) {
            chatMessageMapper.updateGroupPin(currentUserId, groupId, isPinned);
        } else if (targetUserId != null) {
            chatMessageMapper.updatePrivatePin(currentUserId, targetUserId, isPinned);
        } else {
            return Result.error("缺少必要参数");
        }
        return Result.success(isPinned == 1 ? "已置顶" : "已取消置顶");
    }

    /**
     * 查询当前会话是否已置顶
     */
    @GetMapping("/pin-status")
    public Result<Boolean> getPinStatus(
            @RequestParam(required = false) Long targetUserId,
            @RequestParam(required = false) Long groupId) {

        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) return Result.error("未登录");

        Integer isPinned = chatMessageMapper.selectPinStatus(currentUserId, targetUserId, groupId);
        return Result.success(isPinned != null && isPinned == 1);
    }

    /**
     * 获取群聊成员列表
     */
    @GetMapping("/group/members")
    public Result<List<User>> getGroupMembers(@RequestParam Long groupId) {
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) return Result.error("未登录");

        List<User> members = chatGroupMapper.selectGroupMembersWithInfo(groupId);
        return Result.success(members);
    }
}