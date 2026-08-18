package com.example.forum.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

@Configuration
public class CorsConfig {

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();

        // 1. 允许哪些域名跨域访问（允许前端开发端口）
        config.addAllowedOriginPattern("*"); // 或指定 "http://localhost:5173"

        // 2. 允许携带 Cookie / Token 等凭证
        config.setAllowCredentials(true);

        // 3. 允许的 HTTP 方法 (GET, POST, PUT, DELETE, OPTIONS 等)
        config.addAllowedMethod("*");

        // 4. 允许的头信息 (例如 authorization, token, content-type 等)
        config.addAllowedHeader("*");

        // 5. 预检请求的有效期（秒）
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        return new CorsFilter(source);
    }
}