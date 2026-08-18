package com.example.forum.config;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.example.forum.utils.JwtUtils;
import com.example.forum.utils.UserContext;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Arrays;
import java.util.List;

@Component
public class JwtInterceptor implements HandlerInterceptor {

    // 路径匹配工具，支持 ** 通配符
    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    // 1. 允许游客访问/查阅的接口列表（包括需要无感读取 Token 的接口）
    private static final List<String> PUBLIC_PATHS = Arrays.asList(
            "/user/login",
            "/user/register",
            "/user/captcha",
            "/post/list",
            "/post/detail",
            "/post/hot",
            "/board/list",
            "/board/detail",
            "/comment/list",
            "/search/**",
            "/interaction/leaderboard",
            "/uploads/**",
            "/websocket/**"
    );

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 💡 跨域预检请求 (OPTIONS) 直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 1. 尝试从请求头中获取 Token（兼容 Authorization 和 token 两种写法）
        String token = request.getHeader("Authorization");
        if (token == null || token.isEmpty()) {
            token = request.getHeader("token");
        }

        // 去除前端可能带上的 "Bearer " 前缀
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }

        // 2. 如果存在 Token，尝试解析并写入上下文
        if (token != null && !token.trim().isEmpty()) {
            try {
                DecodedJWT decodedJWT = JwtUtils.parseToken(token);
                Long userId = decodedJWT.getClaim("userId").asLong();

                if (userId != null) {
                    // 解析成功！写入 UserContext，标识当前为已登录用户
                    UserContext.setUserId(userId);
                }
            } catch (Exception e) {
                // Token 解析失败/过期：不报错，继续往下走，如果是公开接口依然放行（当游客处理）
            }
        }

        // 3. 检查当前请求路径是否在“公开/允许游客访问”列表中
        String uri = request.getRequestURI();
        boolean isPublicPath = PUBLIC_PATHS.stream()
                .anyMatch(pattern -> PATH_MATCHER.match(pattern, uri));

        // 4. 如果是公开接口，或者已经成功解析出了 userId，直接放行！
        if (isPublicPath || UserContext.getUserId() != null) {
            return true;
        }

        // 5. 既不是公开接口，也没有有效 Token：拦截并返回 401
        response.setStatus(401);
        response.setContentType("application/json;charset=utf-8");
        response.getWriter().write("{\"code\":401,\"msg\":\"未登录或Token已失效，拒绝访问\"}");
        return false;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        // 请求结束，清空 ThreadLocal，防止内存泄漏和数据串户
        UserContext.clear();
    }
}