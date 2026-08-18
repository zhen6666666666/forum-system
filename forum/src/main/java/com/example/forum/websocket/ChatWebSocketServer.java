package com.example.forum.websocket;

import com.example.forum.entity.ChatMessage;
import com.example.forum.entity.User;
import com.example.forum.mapper.BlacklistMapper; // 引入 BlacklistMapper
import com.example.forum.mapper.ChatGroupMapper;
import com.example.forum.mapper.ChatMessageMapper;
import com.example.forum.mapper.UserMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.websocket.*;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@ServerEndpoint("/websocket/chat/{userId}")
@Component
public class ChatWebSocketServer {

    private static final ConcurrentHashMap<Long, Session> ONLINE_SESSIONS = new ConcurrentHashMap<>();

    private static ChatGroupMapper chatGroupMapper;
    private static ChatMessageMapper chatMessageMapper;
    private static UserMapper userMapper;
    private static BlacklistMapper blacklistMapper; // 1. 声明静态 BlacklistMapper

    private static final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());

    @Autowired
    public void setChatGroupMapper(ChatGroupMapper mapper) {
        ChatWebSocketServer.chatGroupMapper = mapper;
    }

    @Autowired
    public void setChatMessageMapper(ChatMessageMapper mapper) {
        ChatWebSocketServer.chatMessageMapper = mapper;
    }

    @Autowired
    public void setUserMapper(UserMapper mapper) {
        ChatWebSocketServer.userMapper = mapper;
    }

    // 2. 注入 BlacklistMapper
    @Autowired
    public void setBlacklistMapper(BlacklistMapper mapper) {
        ChatWebSocketServer.blacklistMapper = mapper;
    }

    @OnOpen
    public void onOpen(Session session, @PathParam("userId") Long userId) {
        ONLINE_SESSIONS.put(userId, session);
        System.out.println("⚡ [WebSocket] 用户已连接: " + userId);
    }

    @OnMessage
    public void onMessage(String messageJson, Session session) {
        try {
            if (messageJson != null) {
                String trimmedMsg = messageJson.trim();
                if ("ping".equalsIgnoreCase(trimmedMsg) || trimmedMsg.contains("\"type\":\"ping\"")) {
                    // 回复 pong，维持 WebSocket 连接
                    session.getBasicRemote().sendText("pong");
                    return;
                }
            }

            // 1. 正常业务消息反序列化
            ChatMessage chatMsg = objectMapper.readValue(messageJson, ChatMessage.class);
            chatMsg.setCreateTime(LocalDateTime.now());

            boolean isPrivateChat = (chatMsg.getType() == null || chatMsg.getType() == 1);
            if (isPrivateChat && chatMsg.getToUserId() != null) {
                // 使用 BlacklistMapper 校验双方是否存在拉黑关系
                if (blacklistMapper != null && blacklistMapper.checkAnyBlacklisted(chatMsg.getFromUserId(), chatMsg.getToUserId()) > 0) {

                    ChatMessage failMsg = new ChatMessage();
                    failMsg.setType(1);                  // 私聊类型
                    failMsg.setMsgType("system");
                    failMsg.setFromUserId(0L);           // 设为 0 或 null，代表系统
                    failMsg.setToUserId(chatMsg.getFromUserId()); // 接收人为当前发送者
                    failMsg.setContent("消息发送失败：对方已将你拉黑或已被你拉黑");
                    failMsg.setCreateTime(LocalDateTime.now());

                    // 发回给发送方
                    session.getBasicRemote().sendText(objectMapper.writeValueAsString(failMsg));
                    return; // 拦截终止
                }
            }

            if (userMapper != null) {
                User sender = userMapper.selectById(chatMsg.getFromUserId());
                if (sender != null) {
                    chatMsg.setFromUsername(sender.getUsername());
                    chatMsg.setFromAvatar(sender.getAvatar());
                }
            }

            // 2. 消息落库 save 到 chat_message
            chatMessageMapper.insertMessage(chatMsg);

            // 3. 判断消息类型并推送
            if (chatMsg.getType() != null && chatMsg.getType() == 2) {
                // 群聊推送
                List<Long> memberIds = chatGroupMapper.selectGroupMemberIds(chatMsg.getGroupId());
                for (Long memberId : memberIds) {
                    chatMessageMapper.touchGroupSession(memberId, chatMsg.getGroupId());

                    if (!memberId.equals(chatMsg.getFromUserId())) {
                        Session memberSession = ONLINE_SESSIONS.get(memberId);
                        if (memberSession != null && memberSession.isOpen()) {
                            memberSession.getBasicRemote().sendText(objectMapper.writeValueAsString(chatMsg));
                        }
                    }
                }
            } else {
                // 私聊推送
                chatMessageMapper.touchSession(chatMsg.getFromUserId(), chatMsg.getToUserId());
                Session targetSession = ONLINE_SESSIONS.get(chatMsg.getToUserId());
                if (targetSession != null && targetSession.isOpen()) {
                    targetSession.getBasicRemote().sendText(objectMapper.writeValueAsString(chatMsg));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @OnClose
    public void onClose(@PathParam("userId") Long userId) {
        ONLINE_SESSIONS.remove(userId);
        System.out.println("⚡ [WebSocket] 用户断开连接: " + userId);
    }

    @OnError
    public void onError(Session session, Throwable error) {
        error.printStackTrace();
    }
}