package com.example.forum.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.annotation.Resource;
import java.io.File;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 获取项目运行时的绝对路径，并在根目录下创建一个名为 uploads 的文件夹
        String projectPath = System.getProperty("user.dir");
        String uploadFolder = projectPath + File.separator + "uploads" + File.separator;

        // 自动创建本地文件夹，省去手动创建的麻烦
        File folder = new File(uploadFolder);
        if (!folder.exists()) {
            folder.mkdirs();
        }
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadFolder);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**") // 匹配所有接口
                .allowedOriginPatterns("*") // 允许所有前端域请求（开发环境用 *，生产环境可指定具体域）
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS") // 允许的请求方法
                .allowedHeaders("*") // 允许任何请求头
                .allowCredentials(true) // 允许携带 Cookie / Token
                .maxAge(3600); // 预检请求的有效期（秒）
    }

    @Resource
    private JwtInterceptor jwtInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/**") // 默认拦截所有请求
                .excludePathPatterns(
                        "/user/login",
                        "/user/register",
                        "/user/captcha",
                        "/error",
                        "/uploads/**",
                        "/board/detail",
                        "/user/uploadAvatar",
                        "/upload/**",
                        "/interaction/leaderboard",
                        "/post/hot",
                        "/websocket/**"
                );
    }
}