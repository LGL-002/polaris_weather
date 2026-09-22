package com.example.java_weather_system.modules.user.DTO.command;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PasswordUpdateCommandDTO {
    @NotBlank(message = "旧密码不能为空")
    @Size(min = 6, message = "旧密码长度不能少于 6 个字符")
    private String oldPassword;
    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, message = "新密码长度不能少于 6 个字符")
    private String newPassword;
}
