package com.example.forum.service;

import com.example.forum.entity.User;

import java.util.List;

public interface UserService {
    User login(String username, String password);

    User getById(Long id);

    void updateProfile(String username, String avatar, String bio);

    boolean changePassword(String oldPassword, String newPassword);

    boolean register(User user);
    boolean updateById(User user);

    // 获取所有用户列表
    List<User> getAllUsers();

    // 更新用户角色
    boolean updateUserRole(Long userId, Integer role);

    // 删除用户
    boolean deleteUser(Long userId);
    boolean addUserByAdmin(User user);
}