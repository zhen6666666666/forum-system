package com.example.forum.mapper;

import com.example.forum.entity.User;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface UserMapper {

    // 根据用户名和密码查询用户（用于登录验证）
    @Select("SELECT id, username, avatar, create_time FROM user WHERE username = #{username} AND password = #{password}")
    User selectByUsernameAndPassword(@Param("username") String username, @Param("password") String password);

    // 根据自增 ID 查询完整的用户信息（加上了 bio 字段）
    @Select("SELECT id, uid, openid, username, avatar, bio, role, " +
            "create_time AS createTime, update_time AS updateTime " +
            "FROM user WHERE id = #{id}")
    User selectById(@Param("id") Long id);

    // 模糊搜索用户
    @Select("SELECT id, uid, username, avatar, bio, create_time AS createTime FROM user WHERE username LIKE CONCAT('%', #{keyword}, '%')")
    java.util.List<User> searchUsers(@Param("keyword") String keyword);

    // 更新资料（如果用了这个方法，也顺便支持一下 bio）
    @Update("UPDATE user SET username = #{username}, avatar = #{avatar}, bio = #{bio}, update_time = NOW() WHERE id = #{id}")
    int updateProfile(@Param("id") Long id, @Param("username") String username, @Param("avatar") String avatar, @Param("bio") String bio);

    // 根据ID单独查询密码（用于校验旧密码）
    @Select("SELECT password FROM user WHERE id = #{id}")
    String selectPasswordById(Long id);

    // 更新密码
    @Update("UPDATE user SET password = #{newPassword}, update_time = NOW() WHERE id = #{id}")
    int updatePassword(@Param("id") Long id, @Param("newPassword") String newPassword);

    // 根据用户名查询用户（用于注册查重）
    @Select("SELECT * FROM user WHERE username = #{username}")
    User selectByUsername(@Param("username") String username);

    // 新增用户（注册）
    @Insert("INSERT INTO user(uid, openid, username, password, avatar, role, create_time, update_time) " +
            "VALUES(#{uid}, #{openid}, #{username}, #{password}, #{avatar}, #{role}, NOW(), NOW())")
    int insertUser(User user);

    // 完整更新用户
    @Update("UPDATE `user` SET username = #{username}, avatar = #{avatar}, bio = #{bio}, update_time = NOW() WHERE id = #{id}")
    int updateById(User user);

    // 批量查询用户信息
    @Select("<script>" +
            "SELECT id, username, avatar, bio FROM user WHERE id IN " +
            "<foreach item='id' collection='idList' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "</script>")
    java.util.List<User> selectBatchIds(@Param("idList") java.util.List<Long> idList);

     // 查询所有用户列表（按倒序排列）
    @Select("SELECT id, uid, username, avatar, bio, role, create_time AS createTime FROM `user` ORDER BY id DESC")
    List<User> selectAllUsers();


     // 更新用户角色
    @Update("UPDATE `user` SET role = #{role}, update_time = NOW() WHERE id = #{id}")
    int updateRole(@Param("id") Long id, @Param("role") Integer role);

     // 删除指定用户
    @Delete("DELETE FROM `user` WHERE id = #{id}")
    int deleteById(@Param("id") Long id);
}