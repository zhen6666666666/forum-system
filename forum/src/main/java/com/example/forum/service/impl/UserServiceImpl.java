package com.example.forum.service.impl;

import com.example.forum.entity.User;
import com.example.forum.mapper.UserMapper;
import com.example.forum.service.UserService;
import com.example.forum.utils.UserContext;
import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    @Resource
    private UserMapper userMapper;

    @Override
    public User login(String username, String password) {
        // 1. 基础防御：如果前端传过来的入参为空，直接拒绝，省去一次数据库的 IO 开销
        if (username == null || username.trim().isEmpty() ||
                password == null || password.trim().isEmpty()) {
            return null;
        }

        // 2. 调用 Mapper 去数据库里匹配账号密码
        User user = userMapper.selectByUsernameAndPassword(username.trim(), password);

        // 3. 返回查询结果
        return user;
    }

    @Override
    public User getById(Long id) {
        return userMapper.selectById(id);
    }

    @Override
    public void updateProfile(String username, String avatar, String bio) {
        Long userId = UserContext.getUserId(); // 从 Token 中抓取安全的自增 id
        userMapper.updateProfile(userId, username, avatar, bio);
    }

    @Override
    public boolean changePassword(String oldPassword, String newPassword) {
        Long userId = UserContext.getUserId(); // 安全抓取当前登录人ID

        // 1. 去数据库查出该用户真正的旧密码
        String realOldPassword = userMapper.selectPasswordById(userId);

        // 2. 校验输入的旧密码是否正确（此处对比明文，如果你数据库存的是MD5，记得加密后对比）
        if (realOldPassword == null || !realOldPassword.equals(oldPassword)) {
            return false; // 旧密码不匹配
        }

        // 3. 校验通过，写入新密码
        userMapper.updatePassword(userId, newPassword);
        return true;
    }

    @Override
    public boolean register(User user) {
        // 1. 基础校验：查重用户名
        User existingUser = userMapper.selectByUsername(user.getUsername().trim());
        if (existingUser != null) {
            return false; // 用户名已被占用
        }

        // 2. 补全新用户的属性
        user.setUsername(user.getUsername().trim());

        // 生成唯一业务 UID
        user.setUid("UID_" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase());

        // 如果没有传头像，给一个默认头像网络地址
        if (user.getAvatar() == null || user.getAvatar().trim().isEmpty()) {
            user.setAvatar("https://cdn-icons-png.flaticon.com/512/847/847969.png");
        }

        user.setRole(0);

        // 3. 写入数据库
        userMapper.insertUser(user);
        return true;
    }

    @Override
    public boolean updateById(User user) {
        if (user == null || user.getId() == null) {
            return false;
        }
        // 调用 Mapper 写入数据库，影响行数 > 0 即代表更新成功
        return userMapper.updateById(user) > 0;
    }

    @Override
    public List<User> getAllUsers() {
        return userMapper.selectAllUsers();
    }

    @Override
    public boolean updateUserRole(Long userId, Integer role) {
        if (userId == null || role == null) {
            return false;
        }
        return userMapper.updateRole(userId, role) > 0;
    }

    @Override
    public boolean deleteUser(Long userId) {
        if (userId == null) {
            return false;
        }
        return userMapper.deleteById(userId) > 0;
    }

    @Override
    public boolean addUserByAdmin(User user) {
        // 1. 用户名查重
        User existingUser = userMapper.selectByUsername(user.getUsername().trim());
        if (existingUser != null) {
            return false; // 用户名已存在
        }

        // 2. 补全默认信息
        user.setUsername(user.getUsername().trim());
        user.setUid("UID_" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase());

        // 如果没有传头像，使用默认头像
        if (user.getAvatar() == null || user.getAvatar().trim().isEmpty()) {
            user.setAvatar("https://cdn-icons-png.flaticon.com/512/847/847969.png");
        }

        // 角色安全校验（默认为 0 普通用户）
        if (user.getRole() == null) {
            user.setRole(0);
        }

        // 3. 执行插入数据库
        return userMapper.insertUser(user) > 0;
    }
}