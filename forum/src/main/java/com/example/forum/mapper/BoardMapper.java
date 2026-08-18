package com.example.forum.mapper;

import com.example.forum.entity.Board;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface BoardMapper {

    // 1. 板块主页：左联查 post 表，实时 COUNT() 统计每个板块下审核通过(status=1)的帖子总数
    @Select("SELECT b.id, b.name, b.description, b.icon, b.create_time AS createTime, " +
            "COUNT(p.id) AS postCount " +
            "FROM board b " +
            "LEFT JOIN post p ON b.id = p.board_id AND p.status = 1 " +
            "GROUP BY b.id " +
            "ORDER BY b.id ASC")
    List<Board> selectAllBoards();

    // 2. 板块详情页：实时统计单板块的帖子总数
    @Select("SELECT b.id, b.name, b.description, b.icon, b.create_time AS createTime, " +
            "COUNT(p.id) AS postCount " +
            "FROM board b " +
            "LEFT JOIN post p ON b.id = p.board_id AND p.status = 1 " +
            "WHERE b.id = #{id} " +
            "GROUP BY b.id")
    Board selectById(Long id);

    // 3. 递增物理字段（保留备用）
    @Update("UPDATE board SET post_count = post_count + 1 WHERE id = #{id}")
    int incrementPostCount(Long id);

    // 4. 模糊搜索板块（同样加上动态统计）
    @Select("SELECT b.id, b.name, b.description, b.icon, b.create_time AS createTime, " +
            "COUNT(p.id) AS postCount " +
            "FROM board b " +
            "LEFT JOIN post p ON b.id = p.board_id AND p.status = 1 " +
            "WHERE b.name LIKE CONCAT('%', #{keyword}, '%') OR b.description LIKE CONCAT('%', #{keyword}, '%') " +
            "GROUP BY b.id")
    List<Board> searchBoards(@Param("keyword") String keyword);

    @Insert("INSERT INTO board (name, description, icon, post_count, create_time) " +
            "VALUES (#{name}, #{description}, #{icon}, 0, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertBoard(Board board);

    @Delete("DELETE FROM board WHERE id = #{id}")
    int deleteById(Long id);

    @Update("UPDATE board SET post_count = GREATEST(0, post_count - 1) WHERE id = #{boardId}")
    int decrementPostCount(Long boardId);
}