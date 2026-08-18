package com.example.forum.controller;

import com.example.forum.config.Result;
import com.example.forum.entity.Board;
import com.example.forum.service.BoardService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping("/board")
public class BoardController {

    @Resource
    private BoardService boardService;

    /**
     * 获取所有板块列表
     */
    @GetMapping("/list")
    public Result list() {
        List<Board> list = boardService.getAllBoards();
        return Result.success(list);
    }

    /**
     * 获取单个板块详情
     */
    @GetMapping("/detail")
    public Result detail(@RequestParam Long id) {
        Board board = boardService.getBoardById(id);
        return Result.success(board);
    }

    /**
     * 创建板块
     */
    @PostMapping("/add")
    public Result<String> addBoard(@RequestBody Board board) {
        try {
            boolean success = boardService.createBoard(board);
            return success ? Result.success("板块创建成功！") : Result.error("创建失败");
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除板块
     */
    @PostMapping("/delete")
    public Result<String> deleteBoard(@RequestParam Long id) {
        try {
            boolean success = boardService.deleteBoard(id);
            return success ? Result.success("板块删除成功！") : Result.error("删除失败");
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}