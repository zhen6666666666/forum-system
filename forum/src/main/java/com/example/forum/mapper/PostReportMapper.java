package com.example.forum.mapper;

import com.example.forum.dto.PostReportVo;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface PostReportMapper {

    // 1. 发起举报（默认状态设为 0：待处理）
    @Insert("INSERT INTO sys_post_report (post_id, user_id, reason, status, create_time) " +
            "VALUES (#{postId}, #{userId}, #{reason}, 0, NOW())")
    int insertReport(@Param("postId") Long postId, @Param("userId") Long userId, @Param("reason") String reason);

    // 2. 根据状态查询举报列表（接收数字状态码 0, 1, 2）
    @Select("SELECT r.id, r.post_id AS postId, r.user_id AS reporterId, r.reason, r.status, r.create_time AS createTime, " +
            "p.title AS postTitle, p.content AS postContent, p.user_id AS postAuthorId, " +
            "u1.username AS reporterName, u2.username AS postAuthor " +
            "FROM sys_post_report r " +
            "LEFT JOIN post p ON r.post_id = p.id " +
            "LEFT JOIN user u1 ON r.user_id = u1.id " +
            "LEFT JOIN user u2 ON p.user_id = u2.id " +
            "WHERE r.status = #{status} " +
            "ORDER BY r.create_time DESC")
    List<PostReportVo> selectReportListByStatus(@Param("status") Integer status);

    // 3. 更新举报单状态（写入数字状态码：1-已处理，2-已驳回）
    @Update("UPDATE sys_post_report SET status = #{status} WHERE id = #{id}")
    int updateReportStatus(@Param("id") Long id, @Param("status") Integer status);
}