package com.example.forum.mapper;

import com.example.forum.dto.PostHotVo;
import com.example.forum.entity.Post;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface PostMapper {

    // 1. 插入新帖子：加入 file_url 和 file_name
    @Insert("INSERT INTO post (user_id, board_id, title, content, media_urls, file_url, file_name, status) " +
            "VALUES (#{userId}, #{boardId}, #{title}, #{content}, #{mediaUrls}, #{fileUrl}, #{fileName}, 0)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertPost(Post post);

    // 更新帖子状态
    @Update("UPDATE post SET status = #{status}, reject_reason = #{rejectReason} WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") Integer status, @Param("rejectReason") String rejectReason);

    // 2. 获取某个板块下的帖子（已加入双向黑名单过滤）
    @Select("<script>" +
            "SELECT p.id, p.user_id AS userId, p.board_id AS boardId, p.title, p.content, " +
            "p.media_urls AS mediaUrls, p.file_url AS fileUrl, p.file_name AS fileName, " +
            "p.status, p.reject_reason AS rejectReason, p.like_count AS likeCount, p.favorite_count AS favoriteCount, p.create_time AS createTime, " +
            "u.username AS username, u.avatar AS avatar, b.name AS boardName " +
            "FROM post p " +
            "LEFT JOIN user u ON p.user_id = u.id " +
            "LEFT JOIN board b ON p.board_id = b.id " +
            "WHERE p.status = 1 " +
            "<if test='boardId != null'> AND p.board_id = #{boardId} </if> " +
            "<if test='currentUserId != null'>" +
            "  AND NOT EXISTS (" +
            "    SELECT 1 FROM blacklist bl " +
            "    WHERE (bl.user_id = #{currentUserId} AND bl.target_user_id = p.user_id) " +
            "       OR (bl.user_id = p.user_id AND bl.target_user_id = #{currentUserId})" +
            "  )" +
            "</if> " +
            "ORDER BY p.create_time DESC" +
            "</script>")
    List<Post> selectApprovedByBoard(@Param("boardId") Long boardId, @Param("currentUserId") Long currentUserId);

    // 3. 搜索帖子（已加入双向黑名单过滤）
    @Select("<script>" +
            "SELECT p.id, p.user_id AS userId, p.board_id AS boardId, p.title, p.content, " +
            "p.media_urls AS mediaUrls, p.file_url AS fileUrl, p.file_name AS fileName, " +
            "p.status, p.reject_reason AS rejectReason, p.like_count AS likeCount, p.favorite_count AS favoriteCount, p.create_time AS createTime, " +
            "u.username AS username, u.avatar AS avatar, b.name AS boardName " +
            "FROM post p " +
            "LEFT JOIN user u ON p.user_id = u.id " +
            "LEFT JOIN board b ON p.board_id = b.id " +
            "WHERE p.status = 1 AND (p.title LIKE CONCAT('%', #{keyword}, '%') OR p.content LIKE CONCAT('%', #{keyword}, '%')) " +
            "<if test='currentUserId != null'>" +
            "  AND NOT EXISTS (" +
            "    SELECT 1 FROM blacklist bl " +
            "    WHERE (bl.user_id = #{currentUserId} AND bl.target_user_id = p.user_id) " +
            "       OR (bl.user_id = p.user_id AND bl.target_user_id = #{currentUserId})" +
            "  )" +
            "</if> " +
            "ORDER BY p.create_time DESC" +
            "</script>")
    List<Post> searchPosts(@Param("keyword") String keyword, @Param("currentUserId") Long currentUserId);

    @Update("UPDATE post SET like_count = like_count + 1 WHERE id = #{postId}")
    int incrementLikeCount(Long postId);

    @Update("UPDATE post SET like_count = like_count - 1 WHERE id = #{postId}")
    int decrementLikeCount(Long postId);

    @Select("SELECT id, title, like_count AS score FROM post WHERE status = 1 ORDER BY like_count DESC, create_time DESC LIMIT 10")
    List<PostHotVo> selectTop10ByLikes();

    // 4. 查询帖子详情
    @Select("SELECT p.id, p.user_id AS userId, p.board_id AS boardId, p.title, p.content, " +
            "p.media_urls AS mediaUrls, p.file_url AS fileUrl, p.file_name AS fileName, " +
            "p.status, p.reject_reason AS rejectReason, p.like_count AS likeCount, p.favorite_count AS favoriteCount, p.create_time AS createTime, " +
            "u.username AS username, u.avatar AS avatar, b.name AS boardName " +
            "FROM post p " +
            "LEFT JOIN user u ON p.user_id = u.id " +
            "LEFT JOIN board b ON p.board_id = b.id " +
            "WHERE p.id = #{id}")
    Post selectById(Long id);

    @Update("UPDATE post SET favorite_count = favorite_count + 1 WHERE id = #{postId}")
    int incrementFavoriteCount(Long postId);

    @Update("UPDATE post SET favorite_count = favorite_count - 1 WHERE id = #{postId}")
    int decrementFavoriteCount(Long postId);

    // 5. 查询个人发起的帖子（用于个人中心查看自己）
    @Select("SELECT p.id, p.user_id AS userId, p.board_id AS boardId, p.title, p.content, " +
            "p.media_urls AS mediaUrls, p.file_url AS fileUrl, p.file_name AS fileName, " +
            "p.status, p.reject_reason AS rejectReason, p.like_count AS likeCount, p.favorite_count AS favoriteCount, p.create_time AS createTime, " +
            "u.username AS username, u.avatar AS avatar, b.name AS boardName " +
            "FROM post p " +
            "LEFT JOIN user u ON p.user_id = u.id " +
            "LEFT JOIN board b ON p.board_id = b.id " +
            "WHERE p.user_id = #{userId} ORDER BY p.create_time DESC")
    List<Post> selectMyPosts(Long userId);

    // 6. 查询我的点赞
    @Select("SELECT p.id, p.user_id AS userId, p.board_id AS boardId, p.title, p.content, " +
            "p.media_urls AS mediaUrls, p.file_url AS fileUrl, p.file_name AS fileName, " +
            "p.status, p.like_count AS likeCount, p.favorite_count AS favoriteCount, p.create_time AS createTime, " +
            "u.username AS username, u.avatar AS avatar, b.name AS boardName " +
            "FROM post p " +
            "JOIN post_like pl ON p.id = pl.post_id " +
            "LEFT JOIN user u ON p.user_id = u.id " +
            "LEFT JOIN board b ON p.board_id = b.id " +
            "WHERE pl.user_id = #{userId} AND p.status = 1 ORDER BY pl.id DESC")
    List<Post> selectMyLikes(Long userId);

    // 7. 查询我的收藏
    @Select("SELECT p.id, p.user_id AS userId, p.board_id AS boardId, p.title, p.content, " +
            "p.media_urls AS mediaUrls, p.file_url AS fileUrl, p.file_name AS fileName, " +
            "p.status, p.like_count AS likeCount, p.favorite_count AS favoriteCount, p.create_time AS createTime, " +
            "u.username AS username, u.avatar AS avatar, b.name AS boardName " +
            "FROM post p " +
            "JOIN post_favorite pf ON p.id = pf.post_id " +
            "LEFT JOIN user u ON p.user_id = u.id " +
            "LEFT JOIN board b ON p.board_id = b.id " +
            "WHERE pf.user_id = #{userId} AND p.status = 1 ORDER BY pf.id DESC")
    List<Post> selectMyFavorites(Long userId);

    // 8. 查询浏览历史
    @Select("SELECT p.id, p.user_id AS userId, p.board_id AS boardId, p.title, p.content, " +
            "p.media_urls AS mediaUrls, p.file_url AS fileUrl, p.file_name AS fileName, " +
            "p.status, p.like_count AS likeCount, p.favorite_count AS favoriteCount, " +
            "ph.update_time AS createTime, " +
            "b.name AS boardName " +
            "FROM post p " +
            "JOIN post_history ph ON p.id = ph.post_id " +
            "LEFT JOIN board b ON p.board_id = b.id " +
            "WHERE ph.user_id = #{userId} ORDER BY ph.update_time DESC")
    List<Post> selectMyHistory(Long userId);

    @Insert("INSERT INTO post_history (user_id, post_id) VALUES (#{userId}, #{postId}) " +
            "ON DUPLICATE KEY UPDATE update_time = NOW()")
    int insertOrUpdateHistory(@Param("userId") Long userId, @Param("postId") Long postId);

    @Delete("DELETE FROM post WHERE id = #{id}")
    int deleteById(Long id);

    // 9. 全表已审核帖子（吐槽广场，已加入双向黑名单过滤）
    @Select("<script>" +
            "SELECT p.id, p.user_id AS userId, p.board_id AS boardId, p.title, p.content, " +
            "p.media_urls AS mediaUrls, p.file_url AS fileUrl, p.file_name AS fileName, " +
            "p.status, p.like_count AS likeCount, p.favorite_count AS favoriteCount, p.create_time AS createTime, " +
            "u.username AS username, u.avatar AS avatar, b.name AS boardName " +
            "FROM post p " +
            "LEFT JOIN user u ON p.user_id = u.id " +
            "LEFT JOIN board b ON p.board_id = b.id " +
            "WHERE p.status = 1 " +
            "<if test='currentUserId != null'>" +
            "  AND NOT EXISTS (" +
            "    SELECT 1 FROM blacklist bl " +
            "    WHERE (bl.user_id = #{currentUserId} AND bl.target_user_id = p.user_id) " +
            "       OR (bl.user_id = p.user_id AND bl.target_user_id = #{currentUserId})" +
            "  )" +
            "</if> " +
            "ORDER BY p.create_time DESC" +
            "</script>")
    List<Post> selectApprovedPosts(@Param("currentUserId") Long currentUserId);

    // 10. 用户已审核帖子（查看他人个人主页的帖子，已加入黑名单校验）
    @Select("<script>" +
            "SELECT p.id, p.user_id AS userId, p.board_id AS boardId, p.title, p.content, " +
            "p.media_urls AS mediaUrls, p.file_url AS fileUrl, p.file_name AS fileName, " +
            "p.status, p.like_count AS likeCount, p.favorite_count AS favoriteCount, p.create_time AS createTime, " +
            "u.username AS username, u.avatar AS avatar, b.name AS boardName " +
            "FROM post p " +
            "LEFT JOIN user u ON p.user_id = u.id " +
            "LEFT JOIN board b ON p.board_id = b.id " +
            "WHERE p.user_id = #{targetUserId} AND p.status = 1 " +
            "<if test='currentUserId != null'>" +
            "  AND NOT EXISTS (" +
            "    SELECT 1 FROM blacklist bl " +
            "    WHERE (bl.user_id = #{currentUserId} AND bl.target_user_id = #{targetUserId}) " +
            "       OR (bl.user_id = #{targetUserId} AND bl.target_user_id = #{currentUserId})" +
            "  )" +
            "</if> " +
            "ORDER BY p.create_time DESC" +
            "</script>")
    List<Post> selectApprovedPostsByUserId(@Param("targetUserId") Long targetUserId, @Param("currentUserId") Long currentUserId);

    @Delete("DELETE FROM post_history WHERE user_id = #{userId} AND post_id = #{postId}")
    void deleteHistory(@Param("userId") Long userId, @Param("postId") Long postId);

    // 查询待审核列表
    @Select("SELECT p.*, u.username, u.avatar, b.name AS boardName " +
            "FROM post p " +
            "LEFT JOIN user u ON p.user_id = u.id " +
            "LEFT JOIN board b ON p.board_id = b.id " +
            "WHERE p.status = 0 ORDER BY p.create_time DESC")
    List<Post> selectPendingPosts();

    // 查询已审核列表
    @Select("SELECT p.*, u.username, u.avatar, b.name AS boardName " +
            "FROM post p " +
            "LEFT JOIN user u ON p.user_id = u.id " +
            "LEFT JOIN board b ON p.board_id = b.id " +
            "WHERE p.status IN (1, 2) ORDER BY p.create_time DESC")
    List<Post> selectAuditedPosts();

    // 11. 重新编辑提交
    @Update("UPDATE post SET title = #{title}, content = #{content}, board_id = #{boardId}, " +
            "media_urls = #{mediaUrls}, file_url = #{fileUrl}, file_name = #{fileName}, status = 0, reject_reason = NULL, update_time = NOW() " +
            "WHERE id = #{id} AND user_id = #{userId}")
    int updatePost(Post post);


}