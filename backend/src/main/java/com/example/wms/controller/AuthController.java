package com.example.wms.controller;

import com.example.wms.dto.ApiResult;
import com.example.wms.dto.LoginRequest;
import com.example.wms.dto.LoginResponse;
import com.example.wms.security.JwtService;
import com.example.wms.security.TokenBlacklist;
import com.example.wms.storage.DataStorage;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 认证接口：登录签发 JWT、登出拉黑 token、查询当前用户。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final DataStorage storage;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenBlacklist blacklist;

    public AuthController(DataStorage storage, PasswordEncoder passwordEncoder,
                          JwtService jwtService, TokenBlacklist blacklist) {
        this.storage = storage;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.blacklist = blacklist;
    }

    @PostMapping("/login")
    public ApiResult<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        Map<String, Object> user = storage.findUserByUsername(request.getUsername().trim());
        String stored = user == null || user.get("password") == null ? "" : user.get("password").toString();
        if (user == null || !passwordEncoder.matches(request.getPassword(), stored)) {
            return ApiResult.fail("用户名或密码错误");
        }
        String token = jwtService.generate(user);
        return ApiResult.success("登录成功", new LoginResponse(
                token, str(user, "username"), str(user, "nickname"), str(user, "role")));
    }

    /** 登出：把当前 token 的 jti 放入黑名单直至其自然过期，之后该 token 无法再使用。 */
    @PostMapping("/logout")
    public ApiResult<?> logout(@RequestHeader(value = "Authorization", required = false) String header) {
        if (header != null && !header.isBlank()) {
            String token = header.startsWith("Bearer ") ? header.substring(7).trim() : header.trim();
            try {
                Claims claims = jwtService.parse(token);
                blacklist.add(claims.getId(), claims.getExpiration().getTime());
            } catch (JwtException ignored) {
                // token 已无效则无需拉黑
            }
        }
        return ApiResult.success("已退出登录", true);
    }

    /** 当前登录用户信息，前端用于展示昵称与角色。 */
    @GetMapping("/me")
    public ApiResult<?> me(org.springframework.security.core.Authentication authentication) {
        Map<String, Object> user = storage.findUserByUsername(authentication.getName());
        if (user == null) return ApiResult.fail("用户不存在");
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("username", user.get("username"));
        info.put("nickname", user.get("nickname"));
        info.put("role", user.get("role"));
        return ApiResult.success(info);
    }

    private String str(Map<String, Object> map, String key) {
        return map.get(key) == null ? "" : map.get(key).toString();
    }
}
