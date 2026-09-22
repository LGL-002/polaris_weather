package com.example.java_weather_system.modules.auth.controller;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.example.java_weather_system.modules.auth.service.AuthService;
import com.example.java_weather_system.modules.auth.DTO.command.AuthLoginCommandDTO;
import com.example.java_weather_system.modules.auth.DTO.command.AuthRegisterCommandDTO;
import com.example.java_weather_system.modules.auth.DTO.response.AuthLoginResponseDTO;
import com.example.java_weather_system.common.response.Result;
import com.example.java_weather_system.security.JwtTokenUtil;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Resource
    private AuthService authService;

    //登录接口
    @PostMapping("/login")
    public Result<AuthLoginResponseDTO> login(@Valid @RequestBody AuthLoginCommandDTO commandDTO){
        AuthLoginResponseDTO result = authService.login(commandDTO);
        return Result.success(result);
    }


    //注册接口
    @PostMapping("/register")
    public Result<AuthLoginResponseDTO.UserDetailResponseDTO> register (@Valid @RequestBody AuthRegisterCommandDTO commandDTO){
        AuthLoginResponseDTO.UserDetailResponseDTO result = authService.register(commandDTO);
        return Result.success(result);
    }

    //获取用户信息
    @GetMapping("/user")
    public AuthLoginResponseDTO.UserDetailResponseDTO getUserInfo(){
        // 如何从token中解析出用户的id
        String token = JwtTokenUtil.getCurrentToken();
        DecodedJWT jwt = JwtTokenUtil.verifyToken(token);
        Long userId = jwt.getClaim("userId").asLong();
        // 调用service层获取用户详情
        AuthLoginResponseDTO.UserDetailResponseDTO result = authService.getUserInfo(userId);
        return authService.getUserInfo(userId);
    }
}
