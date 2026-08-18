package com.example.forum.service;

import com.example.forum.entity.Board;
import java.util.List;

public interface BoardService {
    List<Board> getAllBoards();
    Board getBoardById(Long id);
    boolean createBoard(Board board);
    boolean deleteBoard(Long id);
}