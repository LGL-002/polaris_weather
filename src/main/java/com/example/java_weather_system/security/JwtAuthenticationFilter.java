package com.example.java_weather_system.security;

import com.example.java_weather_system.modules.auth.DTO.response.AuthLoginResponseDTO;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.config.SecurityConfig;
import com.example.java_weather_system.modules.auth.service.impl.AuthServiceImpl;
import com.example.java_weather_system.common.util.ResponseUtil;
import jakarta.annotation.Resource;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Resource
    private AuthServiceImpl authService;
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String requestUri = request.getRequestURI();
        // 检查是否为公开路径
        return SecurityConfig.isPublicPATH(requestUri);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {
        //提取token
        String token = JwtTokenUtil.extractTokenFromRequest(request);
        if (!StringUtils.hasText(token)){
            // 清理上下文
            clearSecurityContext();
            ResponseUtil.writeError(response, ResultCode.ACCESS_UNAUTHORIZED);
            return;
        }

        //验证token并获取用户信息
        JwtTokenUtil.TokenVerificationResult validationResult = JwtTokenUtil.validateToken(token);
        if (validationResult == null || !validationResult.isValid()){
            clearSecurityContext();
            ResponseUtil.writeError(response, ResultCode.TOKEN_INVALID);
            return;
        }

        //查询用户信息并验证
        AuthLoginResponseDTO.UserDetailResponseDTO user;
        try {
            user = authService.getUserInfo(validationResult.getUserId());
        } catch (BusinessException e) {
            // 用户已删除/被禁用时 getUserInfo 抛业务异常；过滤器内没有全局异常处理器兜底，直接写回 403
            clearSecurityContext();
            ResponseUtil.writeError(response, ResultCode.TOKEN_ACCESS_FORBIDDEN);
            return;
        }
        if (user == null ){
            clearSecurityContext();
            ResponseUtil.writeError(response, ResultCode.TOKEN_ACCESS_FORBIDDEN);
            // 写完响应必须终止过滤链，否则会继续设置认证并放行
            return;
        }

        //创建Spring Security认证对象
        List<SimpleGrantedAuthority> authorities = Collections.singletonList(
                new SimpleGrantedAuthority("ROLE_" + validationResult.getRoleType())
        );

        //创建UsernamePasswordAuthenticationToken对象
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                validationResult.getUserId(),
                null,
                authorities
        );

        //设置认证信息到Spring Security上下文
        SecurityContextHolder.getContext().setAuthentication(authentication);

        //将token存储在请求属性中，以便后续使用
        request.setAttribute("jwtToken", token);

        //继续过滤器链
        filterChain.doFilter(request, response);
    }
    // 清理Spring Security上下文
    public void clearSecurityContext(){
        SecurityContextHolder.clearContext();
    }
}
