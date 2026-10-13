package com.example.java_weather_system.modules.user.controller;

import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.user.DTO.command.PasswordUpdateCommandDTO;
import com.example.java_weather_system.modules.user.DTO.command.StatusUpdateCommandDTO;
import com.example.java_weather_system.modules.user.DTO.command.UserQueryCommandDTO;
import com.example.java_weather_system.modules.user.DTO.command.UserUpdateCommandDTO;
import com.example.java_weather_system.modules.user.DTO.response.UserCommonResponseDTO;
import com.example.java_weather_system.common.response.Result;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.modules.user.service.UserService;
import com.example.java_weather_system.security.SecurityUtils;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
public class UserController {

    @Resource
    private UserService userService;

    //获取用户列表
    @GetMapping
    @PreAuthorize("hasRole('ROLE_admin')")
    public Result<PageResponseDTO<UserCommonResponseDTO>> getUserList(@Valid UserQueryCommandDTO commandDTO) {
        PageResponseDTO<UserCommonResponseDTO> response = userService.getUserList(commandDTO);
        return Result.success(response);
    }

    //更新用户信息(通用)
    @PatchMapping("/{id}")
    @PreAuthorize("isAuthenticated()")//判断当前请求的用户是否已经通过身份认证（即已登录）。
    public Result<?> UpdateUser(
            @PathVariable Long id,
            @Valid @RequestBody UserUpdateCommandDTO commandDTO
            ) {
        Long currentUserId = SecurityUtils.getCurrentUserId(); // 获取当前登录用户ID
        // 判断当前用户是否是自己
        if (!currentUserId.equals(id)){
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        userService.updateUser(id, commandDTO);

        return Result.success();
    }

    //更新用户密码
    @PatchMapping("/{id}/password")
    @PreAuthorize("isAuthenticated()")//判断当前请求的用户是否已经通过身份认证（即已登录）。
    public Result<?> updatePassword(@PathVariable Long id, @Valid @RequestBody PasswordUpdateCommandDTO commandDTO) {
        Long currentUserId = SecurityUtils.getCurrentUserId(); // 获取当前登录用户ID
        // 判断当前用户是否是自己
        if (!currentUserId.equals(id)){
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        userService.updatePassword(id, commandDTO);
        return Result.success();
    }

    //更新用户状态
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ROLE_admin')")
    public Result<?> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateCommandDTO commandDTO) {
        userService.updateUserStatus(id, commandDTO);
        return Result.success();
    }

    //软删除用户
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_admin')")
    public Result<?> softDeleteUser(@PathVariable Long id) {
        Long currentUserId = SecurityUtils.getCurrentUserId(); // 获取当前登录用户ID
        // 判断当前用户是否是自己
        if (currentUserId.equals(id)){
            throw new BusinessException(ResultCode.CANNOT_DELETE_SELF);
        }
        userService.softDeleteUser(id);
        return Result.success();
    }
}
