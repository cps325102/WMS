package com.example.wms.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * JWT 认证过滤器：从 Authorization 头解析 token 并构建认证上下文。
 *
 * 约定：
 * 1. 同时兼容裸 token 与 "Bearer " 前缀两种写法（PDA 端与 Web 端统一）。
 * 2. token 无效/过期/已登出时不在这里直接响应，而是放行到授权层，
 *    由 authenticationEntryPoint 统一返回 401 JSON，具体原因放在
 *    authError 请求属性里传递。
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final TokenBlacklist blacklist;

    public JwtAuthFilter(JwtService jwtService, TokenBlacklist blacklist) {
        this.jwtService = jwtService;
        this.blacklist = blacklist;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && !header.isBlank()
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            String token = header.startsWith("Bearer ") ? header.substring(7).trim() : header.trim();
            try {
                Claims claims = jwtService.parse(token);
                if (blacklist.contains(claims.getId())) {
                    request.setAttribute("authError", "登录已失效，请重新登录");
                } else {
                    String role = String.valueOf(claims.get("role", String.class)).toUpperCase();
                    UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                            claims.getSubject(), null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + role)));
                    auth.setDetails(claims);
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            } catch (JwtException | IllegalArgumentException e) {
                request.setAttribute("authError", "登录凭证无效或已过期，请重新登录");
            }
        }
        chain.doFilter(request, response);
    }
}
