package com.example.forum.controller;

import com.example.forum.config.Result;
import com.example.forum.entity.User;
import com.example.forum.mapper.BlacklistMapper;
import com.example.forum.mapper.UserFollowMapper;
import com.example.forum.service.UserFollowService;
import com.example.forum.service.UserService;
import com.example.forum.utils.JwtUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.File;
import java.io.IOException;
import java.util.UUID;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/user")
public class UserController {

    @Resource
    private UserService userService;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody User user) {
        // 1. 调用你之前的业务层登录验证（假设返回完整的 User 对象，失败返回 null）
        User loginUser = userService.login(user.getUsername(), user.getPassword());

        if (loginUser == null) {
            return Result.error("用户名或密码错误");
        }

        // 2. 核心：登录成功，立刻为该用户生成专属的加密 Token
        String token = JwtUtils.createToken(loginUser.getId());

        // 3. 用 Map 将 token 和用户信息打包
        Map<String, Object> responseData = new HashMap<>();
        responseData.put("token", token);
        responseData.put("user", loginUser);

        // 4. 完美返回
        return Result.success(responseData);
    }

    @PostMapping("/updateProfile")
    public Result updateProfile(@RequestBody User user) {
        // 校验前端传过来的显示名称是否为空
        if (user.getUsername() == null || user.getUsername().trim().isEmpty()) {
            return Result.error("展示名称不能为空哦");
        }

        // 用户的 id、uid、openid 等核心字段在底层直接被无视，从而实现了绝对安全的“UID账号锁死”
        userService.updateProfile(user.getUsername(), user.getAvatar(), user.getBio());
        return Result.success("资料更新成功！");
    }

    @GetMapping("/info")
    public Result<User> getUserInfo() {
        // 1. 从你项目现有的 ThreadLocal/拦截器上下文获取当前登录人的自增 id
        Long userId = com.example.forum.utils.UserContext.getUserId();

        // 2. 去数据库捞取最热乎的数据
        User user = userService.getById(userId);

        if (user == null) {
            return Result.error("用户不存在或未登录");
        }

        // 3. 安全防御：切记把密码字段擦除，防止泄露给前端
        user.setPassword(null);

        return Result.success(user);
    }

    @PostMapping("/uploadAvatar")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.error("上传文件不能为空");
        }

        try {
            // 1. 获取文件的原始名称与后缀名 (例如: my_avatar.jpg -> .jpg)
            String originalFilename = file.getOriginalFilename();
            String extName = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extName = originalFilename.substring(originalFilename.lastIndexOf("."));
            }

            // 2. 生成全新的、全球唯一的 UUID 文件名，防止重名覆盖
            String newFileName = UUID.randomUUID().toString() + extName;

            // 3. 确定本地服务器存放图片的绝对路径 (项目根目录/uploads/)
            String dirPath = System.getProperty("user.dir") + File.separator + "uploads";
            File dir = new File(dirPath);
            if (!dir.exists()) {
                dir.mkdirs(); // 如果文件夹不存在，自动创建
            }

            // 4. 将前端传来的文件真正写入到本地磁盘中
            File destFile = new File(dir, newFileName);
            file.transferTo(destFile);

            // 5. 返回给前端相对网络路径 (例如: /uploads/abc-123.jpg)
            String fileNetworkUrl = "/uploads/" + newFileName;
            return Result.success(fileNetworkUrl);

        } catch (IOException e) {
            e.printStackTrace();
            return Result.error("服务器保存图片失败，请重试");
        }
    }

    @PostMapping("/updatePassword")
    public Result updatePassword(@RequestBody Map<String, String> params) {
        String oldPassword = params.get("oldPassword");
        String newPassword = params.get("newPassword");

        if (oldPassword == null || oldPassword.trim().isEmpty() ||
                newPassword == null || newPassword.trim().isEmpty()) {
            return Result.error("原密码和新密码不能为空");
        }

        if (newPassword.length() < 3) { // 简单加个长度校验
            return Result.error("新密码长度不能少于3位");
        }

        boolean success = userService.changePassword(oldPassword, newPassword);
        if (!success) {
            return Result.error("原密码输入错误，请重新输入");
        }

        return Result.success("密码修改成功，请重新登录");
    }

    @PostMapping("/register")
    public Result register(@RequestBody User user) {
        // 1. 基础参数非空校验
        if (user.getUsername() == null || user.getUsername().trim().isEmpty() ||
                user.getPassword() == null || user.getPassword().trim().isEmpty()) {
            return Result.error("用户名和密码不能为空哦！");
        }

        // 2. 密码长度防线
        if (user.getPassword().length() < 3) {
            return Result.error("密码长度不能少于3位！");
        }

        // 3. 执行注册业务
        boolean success = userService.register(user);
        if (!success) {
            return Result.error("该用户名已被注册，请更换一个！");
        }

        return Result.success("注册成功，请重新登录！");
    }

    @GetMapping("/captcha")
    public Result<Map<String, String>> getCaptcha() {
        int width = 130;
        int height = 48;
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics g = image.getGraphics();

        // 1. 填充背景色
        g.setColor(new java.awt.Color(245, 247, 250));
        g.fillRect(0, 0, width, height);

        // 2. 生成 4 位随机验证码
        String chars = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"; // 排除容易混淆的 0,1,I,O
        StringBuilder code = new StringBuilder();
        java.util.Random random = new java.util.Random();
        g.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 26));

        for (int i = 0; i < 4; i++) {
            char c = chars.charAt(random.nextInt(chars.length()));
            code.append(c);
            g.setColor(new java.awt.Color(random.nextInt(120), random.nextInt(120), random.nextInt(120)));
            g.drawString(String.valueOf(c), 26 * i + 15, 34);
        }

        // 3. 绘制几条干扰线
        for (int i = 0; i < 6; i++) {
            g.setColor(new java.awt.Color(random.nextInt(200), random.nextInt(200), random.nextInt(200)));
            g.drawLine(random.nextInt(width), random.nextInt(height), random.nextInt(width), random.nextInt(height));
        }
        g.dispose();

        // 4. 转为 Base64 字符串
        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        try {
            javax.imageio.ImageIO.write(image, "png", baos);
        } catch (Exception e) {
            return Result.error("生成验证码图片失败");
        }
        String base64Image = "data:image/png;base64," + java.util.Base64.getEncoder().encodeToString(baos.toByteArray());

        String captchaKey = UUID.randomUUID().toString();

        // 5. 返回数据包
        Map<String, String> resData = new HashMap<>();
        resData.put("captchaKey", captchaKey);
        resData.put("captchaImage", base64Image);

        return Result.success(resData);
    }

    @Resource
    UserFollowService userFollowService;

    @Resource
    UserFollowMapper userFollowMapper;

    @Resource
    private BlacklistMapper blacklistMapper;

    @GetMapping("/profile")
    public Result<Map<String, Object>> getUserProfile(@RequestParam("userId") Long targetUserId) {
        Long currentUserId = com.example.forum.utils.UserContext.getUserId();

        if (currentUserId != null && !currentUserId.equals(targetUserId)) {
            int count = blacklistMapper.checkBlacklisted(targetUserId, currentUserId);
            if (count > 0) {
                return Result.error( "由于对方隐私设置，无法查看该主页");
            }
        }

        // 1. 获取目标用户信息
        User targetUser = userService.getById(targetUserId);
        if (targetUser == null) {
            return Result.error("用户不存在！");
        }
        targetUser.setPassword(null); // 脱敏处理

        // 2. 获取关注数与粉丝数
        Map<String, Integer> counts = userFollowService.getFollowCounts(targetUserId);

        // 3. 查询关注关系
        boolean isFollowing = false; // 当前用户是否关注了目标用户
        boolean isFollower = false;  // 目标用户是否关注了当前用户
        boolean isSelf = false;      // 是否是登录用户本人
        boolean isBlacked = false;   // 当前登录用户是否拉黑了该目标用户（供前端点亮“已拉黑”按钮）

        if (currentUserId != null) {
            isSelf = currentUserId.equals(targetUserId);
            isFollowing = userFollowService.isFollowing(targetUserId);
            // 调用 mapper 查询对方是否关注了我
            isFollower = userFollowMapper.countFollow(targetUserId, currentUserId) > 0;

            // 顺便查询：当前用户(B)是否拉黑了目标用户(A)，用于前端高亮展示按钮
            isBlacked = blacklistMapper.checkBlacklisted(currentUserId, targetUserId) > 0;
        }

        Map<String, Object> result = new HashMap<>();
        result.put("user", targetUser);
        result.put("followingCount", counts.get("followingCount"));
        result.put("followerCount", counts.get("followerCount"));
        result.put("isFollowing", isFollowing);
        result.put("isFollower", isFollower);
        result.put("isSelf", isSelf);
        result.put("isBlacked", isBlacked);

        return Result.success(result);
    }

    @PostMapping("/update")
    public Result<Boolean> updateUserProfile(@RequestBody User user) {
        Long currentUserId = com.example.forum.utils.UserContext.getUserId();

        System.out.println("Token中的UserId: " + currentUserId);
        System.out.println("前端传来的User.getId(): " + user.getId());

        if (currentUserId == null || user.getId() == null || !currentUserId.equals(user.getId())) {
            return Result.error("只能修改您自己的个人资料哦！");
        }

        // 只更新可修改的个人属性
        User updateTarget = new User();
        updateTarget.setId(currentUserId);
        updateTarget.setUsername(user.getUsername());
        updateTarget.setAvatar(user.getAvatar());
        updateTarget.setBio(user.getBio());

        boolean updated = userService.updateById(updateTarget);
        return Result.success(updated);
    }

    /**
     * 私有辅助方法：校验当前登录请求是否来自于管理员账号
     */
    private boolean checkIsAdmin() {
        Long currentUserId = com.example.forum.utils.UserContext.getUserId();
        if (currentUserId == null) {
            return false;
        }
        User user = userService.getById(currentUserId);
        return user != null && Integer.valueOf(1).equals(user.getRole());
    }

    /**
     * 1. 获取所有用户列表
     */
    @GetMapping("/admin/list")
    public Result<java.util.List<User>> getAllUsers() {
        if (!checkIsAdmin()) {
            return Result.error("无权限操作，仅管理员可访问！");
        }
        java.util.List<User> list = userService.getAllUsers();
        return Result.success(list);
    }

    /**
     * 2. 修改用户角色
     */
    @PostMapping("/admin/updateRole")
    public Result<String> updateUserRole(@RequestBody Map<String, Object> params) {
        if (!checkIsAdmin()) {
            return Result.error("无权限操作，仅管理员可访问！");
        }

        if (params.get("userId") == null || params.get("role") == null) {
            return Result.error("参数不完整！");
        }

        Long targetUserId = Long.valueOf(params.get("userId").toString());
        Integer role = Integer.valueOf(params.get("role").toString());
        Long currentUserId = com.example.forum.utils.UserContext.getUserId();

        // 安全防御：管理员不能取消自身的管理员身份，防止误锁死系统
        if (currentUserId.equals(targetUserId) && role == 0) {
            return Result.error("不能取消自身的管理员身份！");
        }

        boolean success = userService.updateUserRole(targetUserId, role);
        if (success) {
            return Result.success("角色修改成功！");
        }
        return Result.error("修改角色失败！");
    }

    /**
     * 删除用户
     */
    @PostMapping("/admin/delete")
    public Result<String> deleteUser(@RequestBody Map<String, Long> params) {
        if (!checkIsAdmin()) {
            return Result.error("无权限操作，仅管理员可访问！");
        }

        Long targetUserId = params.get("userId");
        if (targetUserId == null) {
            return Result.error("请传入要删除的用户ID！");
        }

        Long currentUserId = com.example.forum.utils.UserContext.getUserId();

        // 核心校验：不能删除自己
        if (currentUserId.equals(targetUserId)) {
            return Result.error("不能删除您自己的账号！");
        }

        boolean success = userService.deleteUser(targetUserId);
        if (success) {
            return Result.success("用户删除成功！");
        }
        return Result.error("删除用户失败！");
    }

    /**
     * 管理员直接添加用户/管理员
     */
    @PostMapping("/admin/add")
    public Result<String> addUserByAdmin(@RequestBody User user) {
        if (!checkIsAdmin()) {
            return Result.error("无权限操作，仅管理员可访问！");
        }

        if (user.getUsername() == null || user.getUsername().trim().isEmpty() ||
                user.getPassword() == null || user.getPassword().trim().isEmpty()) {
            return Result.error("用户名和密码不能为空！");
        }

        boolean success = userService.addUserByAdmin(user);
        if (!success) {
            return Result.error("添加失败，该用户名已存在！");
        }

        return Result.success("用户添加成功！");
    }
}