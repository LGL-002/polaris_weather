package com.example.java_weather_system.modules.user.service;

import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.user.DTO.command.PasswordUpdateCommandDTO;
import com.example.java_weather_system.modules.user.DTO.command.StatusUpdateCommandDTO;
import com.example.java_weather_system.modules.user.DTO.command.UserQueryCommandDTO;
import com.example.java_weather_system.modules.user.DTO.command.UserUpdateCommandDTO;
import com.example.java_weather_system.modules.user.DTO.response.UserCommonResponseDTO;

public interface UserService {
    /**
     * 获取用户列表
     *
     * @param commandDTO 查询条件
     * @return 用户列表
     */
    PageResponseDTO<UserCommonResponseDTO> getUserList(UserQueryCommandDTO commandDTO);
    /**
     * 更新用户信息(通用)
     *
     * @param id         用户 ID
     * @param commandDTO 用户更新请求
     * @return 更新后的用户信息
     */
    void updateUser(Long id, UserUpdateCommandDTO commandDTO);
    /**
     * 修改密码
     *
     * @param id 用户 ID
     * @param commandDTO 密码更新请求
     */
    void updatePassword(Long id, PasswordUpdateCommandDTO commandDTO);
    /**
     * 管理员修改用户状态
     *
     * @param userId  用户 ID
      * @param commandDTO 状态更新请求
     */
    void updateUserStatus(Long userId, StatusUpdateCommandDTO commandDTO);

    /**
     * 软删除用户
     *
     * @param id 用户 ID
     */
    void softDeleteUser(Long id);
}
