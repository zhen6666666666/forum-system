package com.example.forum.service.impl;

import com.example.forum.entity.FriendApply;
import com.example.forum.mapper.FriendMapper;
import com.example.forum.service.FriendService;
import com.example.forum.dto.FriendVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FriendServiceImpl implements FriendService {

    @Autowired
    private FriendMapper friendMapper;

    @Override
    public List<FriendVO> getFriendList(Long userId) {
        return friendMapper.selectFriendList(userId);
    }

    @Override
    public boolean applyFriend(Long fromUserId, Long toUserId, String reason) {
        if (fromUserId.equals(toUserId)) {
            throw new RuntimeException("不能添加自己为好友");
        }
        // 检查是否已经是好友
        if (friendMapper.countFriendship(fromUserId, toUserId) > 0) {
            throw new RuntimeException("对方已经是你的好友");
        }
        FriendApply apply = new FriendApply();
        apply.setFromUserId(fromUserId);
        apply.setToUserId(toUserId);
        apply.setReason(reason == null ? "请求添加你为好友" : reason);
        return friendMapper.insertApply(apply) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean acceptApply(Long currentUserId, Long applyId) {
        FriendApply apply = friendMapper.selectApplyById(applyId);
        if (apply == null || !apply.getToUserId().equals(currentUserId)) {
            throw new RuntimeException("申请记录不存在或无权操作");
        }
        if (apply.getStatus() != 0) {
            throw new RuntimeException("该申请已被处理");
        }

        // 1. 更新申请状态为 1 (已同意)
        friendMapper.updateApplyStatus(applyId, 1);

        // 2. 双向插入好友关系表
        if (friendMapper.countFriendship(apply.getFromUserId(), apply.getToUserId()) == 0) {
            friendMapper.insertFriend(apply.getFromUserId(), apply.getToUserId());
        }
        if (friendMapper.countFriendship(apply.getToUserId(), apply.getFromUserId()) == 0) {
            friendMapper.insertFriend(apply.getToUserId(), apply.getFromUserId());
        }

        return true;
    }

    @Override
    public boolean rejectApply(Long currentUserId, Long applyId) {
        FriendApply apply = friendMapper.selectApplyById(applyId);
        if (apply == null || !apply.getToUserId().equals(currentUserId)) {
            throw new RuntimeException("申请记录不存在或无权操作");
        }
        return friendMapper.updateApplyStatus(applyId, 2) > 0;
    }

    @Override
    public boolean deleteFriend(Long userId, Long friendId) {
        return friendMapper.deleteFriendship(userId, friendId) > 0;
    }

    @Override
    public List<FriendApply> getPendingApplies(Long userId) {
        return friendMapper.selectPendingApplies(userId);
    }
}