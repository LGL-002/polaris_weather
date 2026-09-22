package com.example.java_weather_system.modules.user.enumClass;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;

@Getter
public enum UserRole {
    ADMIN("ADMIN","管理员"),
    USER("USER","用户");

    private final String code;
    private final String label;

    UserRole(String code, String label) {
        this.code = code;
        this.label = label;
    }
    /**
     * 根据代码获取枚举
     */
    @JsonCreator
    public static UserRole fromCode(String code) {
        if (code == null) return null;
        for (UserRole r : values()) if (r.code.equals(code)) return r;
        throw new IllegalArgumentException("Unknown UserRole: " + code);
    }
}
