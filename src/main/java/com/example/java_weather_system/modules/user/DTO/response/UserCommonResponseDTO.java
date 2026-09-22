package com.example.java_weather_system.modules.user.DTO.response;

import cn.hutool.core.util.DesensitizedUtil;
import lombok.Builder;
import lombok.Data;
import java.time.OffsetDateTime;

@Data
@Builder
public class UserCommonResponseDTO {
    private Long id;

    private String uuid;

    private String username;

    // 脱敏手机号：138****0000
    private String phoneNumber;

    // 脱敏邮箱：ad***@weather.com
    private String email;

    private String role;

    private String status;

    private OffsetDateTime createdAt;

    private OffsetDateTime lastLogin;

    private Boolean mfaEnabled;

    // ========== 脱敏处理 ==========
    public String getPhoneNumber() {
        return DesensitizedUtil.desensitized(phoneNumber, DesensitizedUtil.DesensitizedType.MOBILE_PHONE);
    }

    public String getEmail() {
        return DesensitizedUtil.desensitized(email, DesensitizedUtil.DesensitizedType.EMAIL);
    }
}
