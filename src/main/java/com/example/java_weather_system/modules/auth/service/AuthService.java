package com.example.java_weather_system.modules.auth.service;


import com.example.java_weather_system.modules.auth.DTO.command.AuthLoginCommandDTO;
import com.example.java_weather_system.modules.auth.DTO.command.AuthRegisterCommandDTO;
import com.example.java_weather_system.modules.auth.DTO.response.AuthLoginResponseDTO;

public interface AuthService {
    //用户登录
    AuthLoginResponseDTO login(AuthLoginCommandDTO commandDTO);

    //用户注册
    AuthLoginResponseDTO.UserDetailResponseDTO register(AuthRegisterCommandDTO commandDTO);

    //获取用户信息
    AuthLoginResponseDTO.UserDetailResponseDTO getUserInfo(Long userId);
}
