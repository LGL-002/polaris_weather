package com.example.java_weather_system.modules.user.DTO.command;

import jakarta.validation.constraints.Email;
import lombok.Data;

@Data
public class UserUpdateCommandDTO {
    private String phoneNumber;
    @Email
    private String email;

    private String gender;
    private String profileJson;
}
