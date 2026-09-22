package com.example.java_weather_system.modules.user.convert;

import cn.hutool.core.util.DesensitizedUtil;
import cn.hutool.core.util.StrUtil;
import com.example.java_weather_system.modules.auth.DTO.command.AuthRegisterCommandDTO;
import com.example.java_weather_system.modules.auth.DTO.response.AuthLoginResponseDTO;
import com.example.java_weather_system.modules.user.DTO.response.UserCommonResponseDTO;
import com.example.java_weather_system.modules.user.entity.User;
import java.time.OffsetDateTime;


public class UserConvert {

    // 1. 注册相关（保留你原有的方法）
    /**
     * 实体 → 登录响应（你原有的）
     */
    public static AuthLoginResponseDTO.UserDetailResponseDTO entityToDetailResponse (User user){
        return AuthLoginResponseDTO.UserDetailResponseDTO.builder()
                .id(user.getId())
                .uuid(user.getUuid())
                .username(user.getUsername())
                .phoneNumber(user.getPhoneNumber())
                .email(user.getEmail())
                .role(user.getRole())
                .gender(user.getGender())
                .status(user.getStatus())
                .lastLogin(user.getLastLogin())
                .profileJson(user.getProfileJson())
                .oauthProvider(user.getOauthProvider())
                .mfaEnabled(user.isMfaEnabled())
                .preferredLocale(user.getPreferredLocale())
                .createdAt(user.getCreatedAt())
                .build();
    }

    /**
     * 注册命令 → 用户实体
     */
    public static User registerCommandToEntity(AuthRegisterCommandDTO commandDTO,String encodedPassword){
        return User.builder()
                .username(commandDTO.getUsername())
                .passwordHash(encodedPassword)
                .phoneNumber(commandDTO.getPhone())
                .email(commandDTO.getEmail())
                .role("user")
                .gender(commandDTO.getGender())
                .createdAt(OffsetDateTime.now())
                .status("ACTIVE")
                .build();
    }

    /**
     * 构建登录响应
     */
    public static AuthLoginResponseDTO entityToResponse(AuthLoginResponseDTO.UserDetailResponseDTO user , String token){
        return AuthLoginResponseDTO.builder()
                .token(token)
                .roleType(user.getRole())
                .userInfo(user)
                .build();
    }

    // ============================================================
    // 2. 用户管理相关（新增）
    // ============================================================

    /**
     * 实体 → 列表响应 DTO（含脱敏）
     */
    public static UserCommonResponseDTO entityToCommonResponse(User user){
        if (user == null){
            return null;
        }
        return UserCommonResponseDTO.builder()
                .id(user.getId())
                .uuid(user.getUuid())
                .username(user.getUsername())
                .phoneNumber(user.getPhoneNumber())
                .email(user.getEmail())
                .role(user.getRole())
                .status(user.getStatus())
                .lastLogin(user.getLastLogin())
                .mfaEnabled(user.isMfaEnabled())
                .createdAt(user.getCreatedAt())
                .build();
    }

    // ============================================================
    // 4. 脱敏工具方法（私有）
    // ============================================================

    private String desensitizePhone(String phone) {
        if (StrUtil.isBlank(phone)) {
            return null;
        }
        return DesensitizedUtil.desensitized(phone, DesensitizedUtil.DesensitizedType.MOBILE_PHONE);
    }

    private String desensitizeEmail(String email) {
        if (StrUtil.isBlank(email)) {
            return null;
        }
        return DesensitizedUtil.desensitized(email, DesensitizedUtil.DesensitizedType.EMAIL);
    }
}
