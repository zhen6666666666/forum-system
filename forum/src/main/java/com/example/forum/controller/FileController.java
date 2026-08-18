package com.example.forum.controller;

import com.example.forum.config.Result;
import com.example.forum.service.UserService;
import com.example.forum.utils.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/file")
public class FileController {

    @Autowired
    private UserService userService;

    @PostMapping("/deduct-count")
    public Result<String> deductDownloadCount() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error( "请先登录后再进行下载操作");
        }
        return Result.success("扣除成功，准备下载");
    }
}