package com.example.forum.service;

import com.example.forum.entity.FriendApply;
import com.example.forum.dto.FriendVO;

import java.util.List;

public interface FriendService {
    List<FriendVO> getFriendList(Long userId);
    boolean applyFriend(Long fromUserId, Long toUserId, String reason);
    boolean acceptApply(Long currentUserId, Long applyId);
    boolean rejectApply(Long currentUserId, Long applyId);
    boolean deleteFriend(Long userId, Long friendId);
    List<FriendApply> getPendingApplies(Long userId);
}