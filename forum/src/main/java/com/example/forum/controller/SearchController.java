package com.example.forum.controller;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.example.forum.config.Result;
import com.example.forum.entity.SearchVo;
import com.example.forum.service.SearchService;
import com.example.forum.utils.JwtUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/search")
public class SearchController {

    @Resource
    private SearchService searchService;

    // 全局一键搜索接口
    @GetMapping("/global")
    public Result<SearchVo> globalSearch(@RequestParam("keyword") String keyword, HttpServletRequest request) {
        Long currentUserId = null;

        // 💡 1. 从请求头中获取 Authorization Token
        String token = request.getHeader("Authorization");

        // 💡 2. 如果携带了 Token，尝试解析出 userId
        if (token != null && !token.trim().isEmpty()) {
            try {
                DecodedJWT decodedJWT = JwtUtils.parseToken(token);
                if (decodedJWT != null && decodedJWT.getClaim("userId") != null) {
                    currentUserId = decodedJWT.getClaim("userId").asLong();
                }
            } catch (Exception e) {
                // Token 过期或解析失败时，静默忽略，按“未登录状态”继续提供搜索服务
                currentUserId = null;
            }
        }

        // 💡 3. 将 currentUserId 传入 searchService 进行匹配
        SearchVo vo = searchService.globalSearch(keyword, currentUserId);
        return Result.success(vo);
    }
}