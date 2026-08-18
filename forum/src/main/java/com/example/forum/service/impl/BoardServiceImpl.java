package com.example.forum.service.impl;

import com.example.forum.entity.Board;
import com.example.forum.entity.User;
import com.example.forum.mapper.BoardMapper;
import com.example.forum.mapper.UserMapper;
import com.example.forum.service.BoardService;
import com.example.forum.utils.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

@Service
public class BoardServiceImpl implements BoardService {

    @Resource
    private BoardMapper boardMapper;

    @Override
    public List<Board> getAllBoards() {
        return boardMapper.selectAllBoards();
    }

    @Override
    public Board getBoardById(Long id) {
        return boardMapper.selectById(id);
    }

    @Resource
    private UserMapper userMapper;

    /**
     * 1. 新增/创建板块
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createBoard(Board board) {
        // 1. 获取当前登录用户 ID
        Long currentUserId = UserContext.getUserId();
        System.out.println("👉 [DEBUG] 当前 Token 解析出来的 User ID: " + currentUserId);

        User currentUser = userMapper.selectById(currentUserId);
        System.out.println("👉 [DEBUG] 数据库查出的 User 信息: " + currentUser);

        if (currentUser != null) {
            System.out.println("👉 [DEBUG] 查出的 Role 值: " + currentUser.getRole());
        }

        // 2. 校验是否为管理员 (支持 1、"1"、"ADMIN")
        boolean isAdmin = currentUser != null && currentUser.getRole() != null &&
                ("1".equals(String.valueOf(currentUser.getRole())) || "ADMIN".equalsIgnoreCase(String.valueOf(currentUser.getRole())));

        System.out.println("👉 [DEBUG] 是否通过管理员判断: " + isAdmin);

        if (!isAdmin) {
            throw new RuntimeException("无权限：仅管理员可创建板块！");
        }

        if (board.getName() == null || board.getName().trim().isEmpty()) {
            throw new RuntimeException("板块名称不能为空！");
        }

        board.setPostCount(0);
        return boardMapper.insertBoard(board) > 0;
    }

    /**
     * 2. 删除板块
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteBoard(Long boardId) {
        // 获取当前登录用户
        Long currentUserId = UserContext.getUserId();
        User currentUser = userMapper.selectById(currentUserId);

        // 💡 校验是否为管理员
        boolean isAdmin = currentUser != null && currentUser.getRole() != null &&
                ("1".equals(String.valueOf(currentUser.getRole())) || "ADMIN".equalsIgnoreCase(String.valueOf(currentUser.getRole())));

        if (!isAdmin) {
            throw new RuntimeException("无权限：仅管理员可删除板块！");
        }

        Board board = boardMapper.selectById(boardId);
        if (board == null) {
            throw new RuntimeException("该板块不存在或已被删除！");
        }

        return boardMapper.deleteById(boardId) > 0;
    }
}