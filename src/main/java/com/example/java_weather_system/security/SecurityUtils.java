package com.example.java_weather_system.security;

import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.common.exception.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Spring Security 工具类
 * 用于获取当前登录用户信息
 */
public class SecurityUtils {

    /**
     * 获取当前登录用户的 ID
     * <p>需要在 JwtAuthenticationFilter 中将 userId 存入 SecurityContext</p>
     *
     * @return 当前用户 ID（Long）
     * @throws BusinessException 如果用户未登录或无法获取 ID
     */
    public static Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }

        Object principal = authentication.getPrincipal();
        if (principal == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }

        // 如果 principal 是 Long（userId）
        if (principal instanceof Long) {
            return (Long) principal;
        }

        // 如果 principal 是 String（username），则无法直接获取 userId
        // 这种情况下，需要你的 JwtAuthenticationFilter 将 userId 作为 principal 存储
        throw new BusinessException(ResultCode.TOKEN_INVALID);
    }

    /**
     * 获取当前登录用户的用户名
     *
     * @return 用户名（String），如果未登录返回 null
     */
    public static String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        Object principal = authentication.getPrincipal();
        if (principal == null) {
            return null;
        }

        if (principal instanceof String) {
            return (String) principal;
        }

        // 如果 principal 是 UserDetails，可以进一步获取
        if (principal instanceof org.springframework.security.core.userdetails.UserDetails) {
            return ((org.springframework.security.core.userdetails.UserDetails) principal).getUsername();
        }

        return null;
    }

    /**
     * 判断当前用户是否已登录
     *
     * @return true 已登录，false 未登录
     */
    public static boolean isLoggedIn() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.isAuthenticated()
                && !(authentication.getPrincipal() instanceof String && "anonymousUser".equals(authentication.getPrincipal()));
    }

    /**
     * 判断当前用户是否是管理员
     *
     * @return true 是管理员，false 不是或未登录
     */
    public static boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }

}