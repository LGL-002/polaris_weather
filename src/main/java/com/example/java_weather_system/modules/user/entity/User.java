package com.example.java_weather_system.modules.user.entity;


import com.baomidou.mybatisplus.annotation.*;
import lombok.Builder;
import lombok.Data;
import java.time.OffsetDateTime;


/**
 * 用户实体类
 * 对应数据库表：users
 */
@Data
@Builder
@TableName("users")
public class User {
    //用户ID（自增主键）
    @TableId(type = IdType.AUTO)
    private Long id;
    //用户全局唯一标识（UUID）
    @TableField(fill = FieldFill.INSERT)  // 插入时自动填充  // 自动生成 32 位无连字符 UUID
    private String uuid;
    //用户名（登录名）
    private String username;
    //密码哈希（BCrypt 加密）
    @TableField("password_hash")
    private String passwordHash;
    //手机号
    @TableField("phone_number")
    private String phoneNumber;
    //角色：'admin' / 'user'
    private String role;
    //邮箱
    private String email;
    // 性别：'MALE' / 'FEMALE' / 'UNKNOWN'
    private String gender;
    // 用户状态，例如：正常、禁用
    private String status;
    //最后登录时间
    @TableField("last_login")
    private OffsetDateTime lastLogin;
    //用户扩展信息（JSON 格式）
    @TableField("profile_json")
    private String profileJson;
    //OAuth 提供商（如 google, github）
    @TableField("oauth_provider")
    private String oauthProvider;
    // 是否开启双因素认证，默认 FALSE，NOT NULL
    @TableField("mfa_enabled")
    private boolean mfaEnabled;
    //上次修改密码时间
    @TableField("last_password_change")
    private OffsetDateTime lastPasswordChange;
    //用户偏好语言区域，默认 'zh_CN'
    @TableField("preferred_locale")
    private String preferredLocale;
    //创建时间，自动填充 DEFAULT CURRENT_TIMESTAMP
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
    //逻辑删除标志，默认 FALSE，NOT NULL

    @TableField("is_deleted")
    private boolean Deleted;
    //删除时间
    private OffsetDateTime deletedAt;
}