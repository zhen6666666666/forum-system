package com.example.forum.controller;

import com.example.forum.config.Result;
import com.example.forum.entity.Post;
import com.example.forum.entity.User;
import com.example.forum.mapper.UserMapper;
import com.example.forum.service.PostReportService;
import com.example.forum.service.PostService;
import com.example.forum.dto.PostHotVo;
import com.example.forum.mapper.BlacklistMapper;
import com.example.forum.utils.UserContext;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/post")
public class PostController {

    @Resource
    private PostService postService;

    @Resource
    private BlacklistMapper blacklistMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private PostReportService postReportService;

    /**
     * 公共方法：过滤掉包含双向黑名单关系的帖子
     */
    private List<Post> filterBlockedPosts(List<Post> list) {
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null || list == null || list.isEmpty()) {
            return list == null ? java.util.Collections.emptyList() : list;
        }
        return list.stream().filter(post -> {
            if (post == null || post.getUserId() == null) return true;
            Long authorId = post.getUserId();
            if (authorId.equals(currentUserId)) return true;

            // 检查双向拉黑：我是否拉黑了作者，或者作者是否拉黑了我
            boolean iBlocked = blacklistMapper.checkBlacklisted(currentUserId, authorId) > 0;
            boolean heBlocked = blacklistMapper.checkBlacklisted(authorId, currentUserId) > 0;

            // 只要有任意一方拉黑，就从列表中剔除
            return !iBlocked && !heBlocked;
        }).collect(Collectors.toList());
    }

    // 用户发布帖子
    @PostMapping("/publish")
    public Result<Post> publish(@RequestBody Post post) {
        Long currentUserId = UserContext.getUserId();
        post.setUserId(currentUserId);

        try {
            Post publishedPost = postService.publishPost(post);
            return Result.success(publishedPost);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 管理员审核帖子
    @PostMapping("/audit")
    public Result<String> audit(@RequestBody Map<String, Object> params) {
        if (!params.containsKey("postId") || !params.containsKey("status")) {
            return Result.error("请求参数缺失：postId 或 status 不能为空");
        }

        Long postId = Long.valueOf(params.get("postId").toString());
        Integer status = Integer.valueOf(params.get("status").toString());
        String rejectReason = params.getOrDefault("rejectReason", "").toString();

        try {
            boolean isUpdated = postService.auditPost(postId, status, rejectReason);
            if (isUpdated) {
                return Result.success("审核操作成功");
            } else {
                return Result.error("帖子不存在，审核失败");
            }
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }

    //管理员获取审核帖子列表
    @GetMapping("/audit/list")
    public Result<List<Post>> getAuditList(@RequestParam(value = "type", defaultValue = "0") Integer type) {
        try {
            List<Post> list = postService.getAuditPosts(type);
            return Result.success(list);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    //重新编辑/修改已驳回的帖子
    @PostMapping("/update")
    public Result<String> updatePost(@RequestBody Post post) {
        if (post.getId() == null) {
            return Result.error("帖子 ID 不能为空");
        }
        try {
            boolean success = postService.updatePost(post);
            return success ? Result.success("修改成功，已重新提交审核！") : Result.error("修改失败");
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    // 获取 Redis 实时热门吐槽排行榜（前10名）
    @GetMapping("/hot")
    public Result<List<PostHotVo>> getHotRanking() {
        List<PostHotVo> hotList = postService.getHotPostRanking();
        return Result.success(hotList);
    }

    @PostMapping("/like")
    public Result toggleLike(@RequestParam Long postId) {
        if (postId == null) {
            return Result.error("帖子ID不能为空");
        }
        boolean isLiked = postService.toggleLike(postId);
        return Result.success(isLiked);
    }

    @GetMapping("/detail")
    public Result<Post> getPostById(@RequestParam Long id) {
        if (id == null) {
            return Result.error("帖子ID不能为空");
        }
        Post post = postService.getById(id);
        if (post == null) {
            return Result.error("帖子不存在");
        }

        // 💡 核心校验：点进帖子详情时拦截双向拉黑关系
        Long currentUserId = UserContext.getUserId();
        Long authorId = post.getUserId();
        if (currentUserId != null && !currentUserId.equals(authorId)) {
            boolean iBlocked = blacklistMapper.checkBlacklisted(currentUserId, authorId) > 0;
            boolean heBlocked = blacklistMapper.checkBlacklisted(authorId, currentUserId) > 0;
            if (iBlocked || heBlocked) {
                return Result.error("由于双方隐私设置或拉黑限制，无法查看该帖子");
            }
        }

        return Result.success(post);
    }

    @PostMapping("/favorite")
    public Result toggleFavorite(@RequestParam Long postId) {
        if (postId == null) {
            return Result.error("帖子ID不能为空");
        }
        boolean isFavorited = postService.toggleFavorite(postId);
        return Result.success(isFavorited);
    }

    @GetMapping("/my-posts")
    public Result<List<Post>> getMyPosts() {
        return Result.success(postService.getMyPosts());
    }

    @GetMapping("/my-likes")
    public Result<List<Post>> getMyLikes() {
        List<Post> list = postService.getMyLikes();
        return Result.success(filterBlockedPosts(list));
    }

    @GetMapping("/my-favorites")
    public Result<List<Post>> getMyFavorites() {
        List<Post> list = postService.getMyFavorites();
        return Result.success(filterBlockedPosts(list));
    }

    @GetMapping("/my-history")
    public Result<List<Post>> getMyHistory() {
        List<Post> list = postService.getMyHistory();
        return Result.success(filterBlockedPosts(list));
    }

    @GetMapping("/byBoard")
    public Result getPostsByBoard(@RequestParam Long boardId) {
        List<Post> posts = postService.getApprovedPostsByBoard(boardId);
        return Result.success(filterBlockedPosts(posts));
    }

    /**
     * 删除帖子
     */
    @PostMapping("/delete")
    public Result<String> deletePost(@RequestParam Long id) {
        if (id == null) {
            return Result.error("帖子 ID 不能为空！");
        }
        try {
            boolean success = postService.deletePost(id);
            return success ? Result.success("帖子删除成功") : Result.error("删除失败");
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取帖子列表
     */
    @GetMapping("/list")
    public Result<List<Post>> getPostList(@RequestParam(value = "userId", required = false) Long userId) {
        List<Post> list = postService.getPostsByUserId(userId);
        return Result.success(filterBlockedPosts(list)); // 💡 过滤黑名单
    }

    @DeleteMapping("/my-history/{postId}")
    public Result deleteHistory(@PathVariable Long postId, HttpServletRequest request) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error("用户未登录或会话已过期");
        }

        postService.deleteHistory(userId, postId);
        return Result.success("删除成功");
    }

    /**
     * 举报帖子接口
     */
    @PostMapping("/report")
    public Result<String> reportPost(@RequestBody Map<String, Object> params) {
        // 1. 获取当前登录用户 ID 并查询 User 对象
        Long currentUserId = UserContext.getUserId();
        if (currentUserId == null) {
            return Result.error("请先登录！");
        }

        User currentUser = userMapper.selectById(currentUserId);
        if (currentUser == null) {
            return Result.error("用户不存在或登录已失效！");
        }

        // 2. 校验：管理员不能发起举报
        boolean isAdmin = currentUser.getRole() != null &&
                ("1".equals(String.valueOf(currentUser.getRole())) || "ADMIN".equalsIgnoreCase(String.valueOf(currentUser.getRole())));
        if (isAdmin) {
            return Result.error("管理员无需发起举报，可直接管理删除帖子！");
        }

        if (params == null || !params.containsKey("postId")) {
            return Result.error("参数缺失：postId 不能为空！");
        }

        Long postId = Long.valueOf(params.get("postId").toString());
        String reason = params.get("reason") != null ? params.get("reason").toString() : "违规内容";

        // 3. 查询帖子信息，校验作者不能举报自己的帖子
        Post post = postService.getById(postId);
        if (post == null) {
            return Result.error("帖子不存在或已被删除！");
        }
        if (post.getUserId().equals(currentUserId)) {
            return Result.error("您不能举报自己发布的帖子！");
        }

        // 4. 保存举报记录
        boolean success = postReportService.addReport(postId, currentUserId, reason);
        if (!success) {
            return Result.error("举报失败，请稍后重试！");
        }

        return Result.success("举报成功，管理员将尽快审核！");
    }
}