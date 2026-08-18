package com.example.forum.controller;

import com.example.forum.config.Result;
import com.example.forum.entity.FriendApply;
import com.example.forum.service.FriendService;
import com.example.forum.dto.FriendVO;
import com.example.forum.utils.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/friend")
public class FriendController {

    @Autowired
    private FriendService friendService;

    /**
     * 从 ThreadLocal 上下文获取当前用户 ID
     */
    private Long getCurrentUserId(HttpServletRequest request) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new RuntimeException("未登录或登录已过期");
        }
        return userId;
    }

    /**
     * 1. 获取好友列表
     */
    @GetMapping("/list")
    public Result<List<FriendVO>> getFriendList(HttpServletRequest request) {
        try {
            Long currentUserId = getCurrentUserId(request);
            List<FriendVO> list = friendService.getFriendList(currentUserId);
            return Result.success(list);
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 2. 发送加好友申请
     */
    @PostMapping("/apply")
    public Result<String> applyFriend(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        try {
            Long fromUserId = getCurrentUserId(request);

            if (params == null || !params.containsKey("toUserId") || params.get("toUserId") == null) {
                return Result.fail("目标用户ID不能为空");
            }

            Long toUserId = Long.parseLong(params.get("toUserId").toString());
            String reason = params.containsKey("reason") && params.get("reason") != null
                    ? params.get("reason").toString()
                    : "请求加为好友";

            friendService.applyFriend(fromUserId, toUserId, reason);
            return Result.success("申请已发送");
        } catch (RuntimeException e) {
            // ⭐️ 捕获业务异常（如：不能添加自己、已经是好友等），优雅返回提示
            return Result.fail(e.getMessage());
        } catch (Exception e) {
            return Result.fail("发送申请失败：" + e.getMessage());
        }
    }

    /**
     * 3. 查询收到的待处理申请列表
     */
    @GetMapping("/apply/list")
    public Result<List<FriendApply>> getPendingApplies(HttpServletRequest request) {
        try {
            Long currentUserId = getCurrentUserId(request);
            List<FriendApply> applies = friendService.getPendingApplies(currentUserId);
            return Result.success(applies);
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 4. 同意好友申请
     */
    @PostMapping("/accept")
    public Result<String> acceptApply(@RequestParam("applyId") Long applyId, HttpServletRequest request) {
        try {
            Long currentUserId = getCurrentUserId(request);
            friendService.acceptApply(currentUserId, applyId);
            return Result.success("已通过好友申请");
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 5. 拒绝好友申请
     */
    @PostMapping("/reject")
    public Result<String> rejectApply(@RequestParam("applyId") Long applyId, HttpServletRequest request) {
        try {
            Long currentUserId = getCurrentUserId(request);
            friendService.rejectApply(currentUserId, applyId);
            return Result.success("已拒绝好友申请");
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 6. 删除好友
     */
    @DeleteMapping("/{friendId}")
    public Result<String> deleteFriend(@PathVariable("friendId") Long friendId, HttpServletRequest request) {
        try {
            Long currentUserId = getCurrentUserId(request);
            friendService.deleteFriend(currentUserId, friendId);
            return Result.success("好友已删除");
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }
}