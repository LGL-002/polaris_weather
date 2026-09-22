package com.example.java_weather_system.modules.auth.DTO.response;

import cn.hutool.core.util.DesensitizedUtil;
import lombok.Builder;
import lombok.Data;
import java.time.OffsetDateTime;

@Data
@Builder
public class AuthLoginResponseDTO {
    private String token;
    private String roleType;
    private UserDetailResponseDTO userInfo;

    @Data
    @Builder
    public static class UserDetailResponseDTO {
        private Long id;
        private String uuid;
        private String username;
        private String phoneNumber;
        private String email;
        private OffsetDateTime createdAt;
        private String role;
        private String gender;
        private String status;
        private OffsetDateTime lastLogin;
        private String profileJson;
        private String oauthProvider;
        private boolean mfaEnabled;
        private String preferredLocale;

        //查询用户信息时,对手机号,邮箱脱敏
        public String getPhoneNumber(){
            return DesensitizedUtil.desensitized(this.phoneNumber,DesensitizedUtil.DesensitizedType.MOBILE_PHONE);
        }
        public String getEmail(){
            return DesensitizedUtil.desensitized(this.email,DesensitizedUtil.DesensitizedType.EMAIL);
        }
    }
}
