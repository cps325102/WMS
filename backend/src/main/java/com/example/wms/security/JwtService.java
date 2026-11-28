package com.example.wms.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

/**
 * JWT 签发与校验。
 *
 * 密钥与有效期来自配置（wms.jwt.*），生产环境通过环境变量
 * WMS_JWT_SECRET / WMS_JWT_EXPIRE_MINUTES 覆盖，密钥长度不得少于 32 字节。
 */
@Component
public class JwtService {

    private final SecretKey key;
    private final long expireMinutes;

    public JwtService(@Value("${wms.jwt.secret}") String secret,
                      @Value("${wms.jwt.expire-minutes}") long expireMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireMinutes = expireMinutes;
    }

    /**
     * 为用户签发 token。
     * subject = 用户名；jti 随机生成，登出时进黑名单；role 用于 RBAC 鉴权。
     */
    public String generate(Map<String, Object> user) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(user.get("username")))
                .id(UUID.randomUUID().toString())
                .claim("uid", ((Number) user.get("id")).longValue())
                .claim("role", String.valueOf(user.get("role")))
                .claim("nickname", user.get("nickname") == null ? "" : String.valueOf(user.get("nickname")))
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expireMinutes * 60_000L))
                .signWith(key)
                .compact();
    }

    /** 校验并解析 token；签名不符、格式错误或已过期时抛 JwtException。 */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
