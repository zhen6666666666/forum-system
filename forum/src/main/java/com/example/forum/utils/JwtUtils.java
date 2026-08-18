package com.example.forum.utils;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import java.util.Date;

public class JwtUtils {
    // 签名密钥
    private static final String SECRET = "forum_secure_key_2026_top_secret";
    // 过期时间：7 天
    private static final long EXPIRE_TIME = 7 * 24 * 60 * 60 * 1000;

    /**
     * 生成 Token
     */
    public static String createToken(Long userId) {
        return JWT.create()
                .withClaim("userId", userId) // 把用户ID加密塞进载荷
                .withExpiresAt(new Date(System.currentTimeMillis() + EXPIRE_TIME))
                .sign(Algorithm.HMAC256(SECRET));
    }

    /**
     * 验证并解析 Token
     */
    public static DecodedJWT parseToken(String token) {
        return JWT.require(Algorithm.HMAC256(SECRET))
                .build()
                .verify(token); // 如果过期或被篡改，这里会直接抛出异常
    }
}