package com.example.forum.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.forum.entity.Blacklist;
import org.apache.ibatis.annotations.*;

@Mapper
public interface BlacklistMapper extends BaseMapper<Blacklist> {

    // 1. 检查 A 是否拉黑了 B（单向）
    @Select("SELECT COUNT(*) FROM blacklist WHERE user_id = #{userId} AND target_user_id = #{targetUserId}")
    int checkBlacklisted(@Param("userId") Long userId, @Param("targetUserId") Long targetUserId);

    // 2. 检查 A、B 之间是否存在任意拉黑关系（双向）
    @Select("SELECT COUNT(*) FROM blacklist WHERE (user_id = #{u1} AND target_user_id = #{u2}) OR (user_id = #{u2} AND target_user_id = #{u1})")
    int checkAnyBlacklisted(@Param("u1") Long u1, @Param("u2") Long u2);
}