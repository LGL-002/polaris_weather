package com.example.java_weather_system.modules.user.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.user.DTO.command.PasswordUpdateCommandDTO;
import com.example.java_weather_system.modules.user.DTO.command.StatusUpdateCommandDTO;
import com.example.java_weather_system.modules.user.DTO.command.UserQueryCommandDTO;
import com.example.java_weather_system.modules.user.DTO.command.UserUpdateCommandDTO;
import com.example.java_weather_system.modules.user.DTO.response.UserCommonResponseDTO;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.modules.user.mapper.UserMapper;
import com.example.java_weather_system.modules.user.convert.UserConvert;
import com.example.java_weather_system.modules.user.entity.User;
import com.example.java_weather_system.modules.user.service.UserService;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserServiceImpl implements UserService {
    @Resource
    private UserMapper userMapper;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    //查询用户列表业务处理
    @Override
    public PageResponseDTO<UserCommonResponseDTO> getUserList(UserQueryCommandDTO commandDTO){
        // 1. 构建 MyBatis-Plus 分页对象
        Page<User> page = new Page<>(commandDTO.getPageNum(), commandDTO.getPageSize());
        //构建查询条件
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        //查询未被删除用户
        queryWrapper.eq("is_deleted",false);
        //模糊查询
        if (StrUtil.isNotBlank(commandDTO.getKeyword())){
            queryWrapper.and(
                    w -> w
                            .like("username", commandDTO.getKeyword())
                            .or()
                            .like("phone_number", commandDTO.getKeyword())
                            .or()
                            .like("email", commandDTO.getKeyword())
            );
        }
        //状态查询
        if (StrUtil.isNotBlank(commandDTO.getStatus())){
            queryWrapper.eq("status", commandDTO.getStatus());
        }
        //角色查询
        if (StrUtil.isNotBlank(commandDTO.getRole())){
            queryWrapper.eq("role",commandDTO.getRole());
        }
        //排序处理
        if (StrUtil.isNotBlank(commandDTO.getSortField())){
            boolean isAsc = "ASC".equalsIgnoreCase(commandDTO.getSortOrder());
            queryWrapper.orderBy(true,isAsc,StrUtil.toUnderlineCase(commandDTO.getSortField()));
        }else {
            // 默认按创建时间倒序
            queryWrapper.orderByDesc("created_at");
        }
        // 3. 执行查询
        Page<User> userPage = userMapper.selectPage(page, queryWrapper);
        List<UserCommonResponseDTO> responseDTOList = userPage.getRecords().stream()
                .map(UserConvert::entityToCommonResponse)
                .collect(Collectors.toList());
        return new PageResponseDTO<>(responseDTOList, userPage.getTotal(), commandDTO.getPageNum(), commandDTO.getPageSize());
    }

    //更新用户信息业务处理
    @Override
    public void updateUser(Long id, UserUpdateCommandDTO commandDTO){
        //构建查询条件
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getId, id);
        User user = userMapper.selectOne(queryWrapper);
        if (user == null){
            throw new BusinessException(ResultCode.USER_NOT_EXIST, HttpStatus.NOT_FOUND);
        }
        //电话号码
        if (StrUtil.isNotBlank(commandDTO.getPhoneNumber())){
            user.setPhoneNumber(commandDTO.getPhoneNumber());
        }
        //邮箱
        if (StrUtil.isNotBlank(commandDTO.getEmail())){
            user.setEmail(commandDTO.getEmail());
        }
        //性别
        if (StrUtil.isNotBlank(commandDTO.getGender())){
            user.setGender(commandDTO.getGender());
        }
        //profileJson
        if (StrUtil.isNotBlank(commandDTO.getProfileJson())){
            user.setProfileJson(commandDTO.getProfileJson());
        }
        //数据库更新
        userMapper.updateById(user);
    }

    //更新用户密码
    @Override
    public void updatePassword(Long id, PasswordUpdateCommandDTO commandDTO){
        //获取用户
        User user = userMapper.selectById(id);
        if (user == null){
            throw new BusinessException(ResultCode.USER_NOT_EXIST, HttpStatus.NOT_FOUND);
        }
        if (!passwordEncoder.matches(commandDTO.getOldPassword().trim(), user.getPasswordHash())){
            throw new BusinessException(ResultCode.OLD_PASSWORD_ERROR);
        }
        user.setPasswordHash(passwordEncoder.encode(commandDTO.getNewPassword().trim()));
        user.setLastPasswordChange(OffsetDateTime.now());
        //数据库更新
        userMapper.updateById(user);
    }

    //更新用户状态(管理员权限)
    @Override
    public void updateUserStatus(Long id, StatusUpdateCommandDTO commandDTO){
        //查询用户
        User user = userMapper.selectById(id);
        if (user == null){
            throw new BusinessException(ResultCode.USER_NOT_EXIST, HttpStatus.NOT_FOUND);
        }
        user.setStatus(commandDTO.getStatus());
        //数据库更新
        userMapper.updateById(user);
    }

    //软删除用户
    @Override
    public void softDeleteUser(Long id){
        User user = userMapper.selectById(id);
        if (user == null){
            throw new BusinessException(ResultCode.USER_NOT_EXIST, HttpStatus.NOT_FOUND);
        }
        user.setStatus("DELETED");
        user.setDeleted(true);
        user.setDeletedAt(OffsetDateTime.now());
        //数据库更新
        userMapper.updateById(user);
    }
}
