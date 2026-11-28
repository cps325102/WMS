package com.example.wms.security;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登出 token 黑名单（单机内存实现）。
 *
 * JWT 签发后无法直接作废：登出时把 token 的 jti 放入黑名单，
 * 过滤器命中黑名单即视为未认证；条目在 token 自然过期后由定时任务清理。
 * 将来多实例部署时，把本类替换为 Redis 实现即可，过滤器与控制器无需改动。
 */
@Component
public class TokenBlacklist {

    private final Map<String, Long> jtiExpireAt = new ConcurrentHashMap<>();

    public void add(String jti, long expireAtMillis) {
        if (jti == null) return;
        jtiExpireAt.put(jti, expireAtMillis);
    }

    public boolean contains(String jti) {
        return jti != null && jtiExpireAt.containsKey(jti);
    }

    /** 每 10 分钟清理已过期的条目，防止内存无限增长。 */
    @Scheduled(fixedDelay = 10 * 60 * 1000L)
    public void evictExpired() {
        long now = System.currentTimeMillis();
        jtiExpireAt.values().removeIf(expireAt -> expireAt <= now);
    }
}
