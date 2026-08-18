package com.example.forum.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ChatMessage {
    private Long id;            // 主键ID
    private Long fromUserId;    // 发送者ID
    private Long toUserId;      // 接收者ID (私聊对象)
    private Long groupId;       // 群小组ID (群聊专属)
    private String content;     // 聊天文字内容/图片URL/文档URL
    private Integer type;       // 1-一对一私聊，2-群聊
    private String msgType;     // 消息类型: text-文字, image-图片, file-文件
    private String fileName;    // 文档/文件原名

    private String fromUsername;
    private String fromAvatar;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    private LocalDateTime createTime; // 消息发送时间
}