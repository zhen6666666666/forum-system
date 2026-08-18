package com.example.forum.controller;

import com.example.forum.config.Result;
import com.example.forum.entity.ChatGroup;
import com.example.forum.entity.ChatGroupMember;
import com.example.forum.entity.User;
import com.example.forum.mapper.ChatGroupMapper;
import com.example.forum.mapper.ChatMessageMapper;
import com.example.forum.utils.UserContext;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/chat/group")
public class ChatGroupController {

    @Resource
    private ChatGroupMapper chatGroupMapper;

    @Resource
    private ChatMessageMapper chatMessageMapper;

    /**
     * 获取建群可选联系人列表（好友、曾经联系过的用户、同群用户）
     */
    @GetMapping("/candidate-contacts")
    public Result<List<User>> getCandidateContacts() {
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) return Result.error("未登录");

        List<User> candidates = chatGroupMapper.selectCandidateContacts(currentUserId);
        return Result.success(candidates);
    }

    /**
     * 发起建群邀请
     */
    @PostMapping("/create")
    public Result<String> createGroup(@RequestBody Map<String, Object> body) {
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) return Result.error("未登录");

        String name = (String) body.get("name");
        List<Integer> invitedUserIds = (List<Integer>) body.get("invitedUserIds");

        if (invitedUserIds == null || invitedUserIds.size() < 2) {
            return Result.error("发起群聊至少需要选择 2 位联系人");
        }

        // 1. 创建群组 (状态: 0-待成立)
        ChatGroup group = new ChatGroup();
        group.setName(name);
        group.setOwnerId(currentUserId);
        chatGroupMapper.insertGroup(group);

        // 2. 群主自动为已同意状态 (status = 1)
        chatGroupMapper.insertMember(group.getId(), currentUserId, 1);

        // 3. 被邀请人设为待同意状态 (status = 0)
        for (Integer uid : invitedUserIds) {
            chatGroupMapper.insertMember(group.getId(), uid.longValue(), 0);
        }

        return Result.success("邀请已发送");
    }

    /**
     *  在现有群聊中邀请新成员加入
     */
    @PostMapping("/invite")
    public Result<String> inviteMembers(@RequestBody Map<String, Object> body) {
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) return Result.error("未登录");

        Long groupId = body.get("groupId") != null ? Long.valueOf(body.get("groupId").toString()) : null;
        List<Integer> invitedUserIds = (List<Integer>) body.get("invitedUserIds");

        if (groupId == null || invitedUserIds == null || invitedUserIds.isEmpty()) {
            return Result.error("参数不完整");
        }

        // 1. 校验群组合法性
        ChatGroup group = chatGroupMapper.selectById(groupId);
        if (group == null || (group.getStatus() != null && group.getStatus() == 2)) {
            return Result.error("群聊不存在或已被解散");
        }

        // 2. 校验发起人是否为当前群的正式成员 (status = 1)
        ChatGroupMember currentMember = chatGroupMapper.selectMember(groupId, currentUserId);
        if (currentMember == null || currentMember.getStatus() == null || currentMember.getStatus() != 1) {
            return Result.error("只有群成员才能邀请新人加入");
        }

        // 3. 遍历并添加被邀请人
        int inviteSuccessCount = 0;
        for (Integer uid : invitedUserIds) {
            Long invitedUserId = uid.longValue();

            // 跳过自己
            if (invitedUserId.equals(currentUserId)) continue;

            ChatGroupMember existMember = chatGroupMapper.selectMember(groupId, invitedUserId);
            if (existMember == null) {
                // 未加入过，直接插入待同意记录 (status = 0)
                chatGroupMapper.insertMember(groupId, invitedUserId, 0);
                inviteSuccessCount++;
            } else if (existMember.getStatus() == 2) {
                // 之前拒绝过，重新邀请重置状态为待同意 (status = 0)
                chatGroupMapper.updateMemberStatus(groupId, invitedUserId, 0);
                inviteSuccessCount++;
            }
            // 若 status == 1 (已在群内) 或 status == 0 (已被邀请待确认)，则不重置
        }

        if (inviteSuccessCount == 0) {
            return Result.error("选中的用户已在群中或已被邀请");
        }

        return Result.success("邀请已发送，等待对方同意");
    }

    /**
     * 获取我的待确认邀请列表
     */
    @GetMapping("/pending-invitations")
    public Result<List<Map<String, Object>>> getPendingInvitations() {
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) return Result.error("未登录");
        return Result.success(chatGroupMapper.selectPendingInvitations(currentUserId));
    }

    /**
     * 响应群聊邀请
     */
    @PostMapping("/respond-invite")
    public Result<String> respondInvite(@RequestParam Long groupId, @RequestParam Boolean agree) {
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) return Result.error("未登录");

        ChatGroup group = chatGroupMapper.selectById(groupId);
        if (group == null) return Result.error("群聊不存在");

        if (!agree) {
            chatGroupMapper.updateMemberStatus(groupId, currentUserId, 2); // 2-已拒绝
            return Result.success("已拒绝群邀请");
        }

        // 1. 更新当前成员状态为已同意 (1)
        chatGroupMapper.updateMemberStatus(groupId, currentUserId, 1);

        // 2. 检查当前已同意的人数
        int agreedCount = chatGroupMapper.countAgreedMembers(groupId);

        // 3. 判断群聊状态
        if (group.getStatus() != null && group.getStatus() == 0) {
            // 当已同意人数达到 3 人及以上时，自动宣布建群成立
            if (agreedCount >= 3) {
                // 标记群聊已成立 (status = 1)
                chatGroupMapper.updateGroupStatus(groupId, 1);

                // 为所有已同意的群成员激活/创建群会话关系
                List<Long> memberIds = chatGroupMapper.selectGroupMemberIds(groupId);
                for (Long memberId : memberIds) {
                    chatMessageMapper.touchGroupSession(memberId, groupId);
                }
                return Result.success("已有 3 人同意，群聊正式成立！");
            }
            return Result.success("已同意，目前已有 " + agreedCount + " 人同意，达到 3 人即可成立");
        }

        // 若群聊在此之前已经成立，则直接将当前用户拉入已成立的群聊
        chatMessageMapper.touchGroupSession(currentUserId, groupId);
        return Result.success("已成功加入群聊！");
    }
}