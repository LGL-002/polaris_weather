package com.example.java_weather_system.modules.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.java_weather_system.modules.auth.DTO.command.AuthLoginCommandDTO;
import com.example.java_weather_system.modules.auth.DTO.command.AuthRegisterCommandDTO;
import com.example.java_weather_system.modules.auth.DTO.response.AuthLoginResponseDTO;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.modules.auth.service.AuthService;
import com.example.java_weather_system.modules.user.entity.User;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.modules.user.mapper.UserMapper;
import com.example.java_weather_system.modules.user.convert.UserConvert;
import com.example.java_weather_system.security.JwtTokenUtil;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;

@Service
public class AuthServiceImpl implements AuthService {

    @Resource
    private UserMapper userMapper;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    //用户登录业务处理
    @Override
    public AuthLoginResponseDTO login(AuthLoginCommandDTO commandDTO){
        //1.构建查询条件
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername,commandDTO.getUsername())
                .eq(User::isDeleted, false);
        //2.执行查询
        User user = userMapper.selectOne(queryWrapper);

        //用户是否存在
        if (user == null){
            throw new BusinessException(ResultCode.USER_NOT_EXIST, HttpStatus.NOT_FOUND);
        }

        //验证密码
        String inputPassword = commandDTO.getPassword().trim();
        if (!passwordEncoder.matches(inputPassword, user.getPasswordHash())){
            throw new BusinessException(ResultCode.PASSWORD_ERROR);
        }
        // 4. 校验账号状态（只有 ACTIVE 才能登录）
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_DISABLED);
        }
        //更新用户信息
        //更新用户最后一次登录时间
        user.setLastLogin(OffsetDateTime.now());
        userMapper.updateById(user);

        //JWT Token生成
        String token = JwtTokenUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        AuthLoginResponseDTO.UserDetailResponseDTO userDetail = UserConvert.entityToDetailResponse(user);
        return UserConvert.entityToResponse(userDetail, token);
    }

    //用户注册业务处理
    @Override
    public AuthLoginResponseDTO.UserDetailResponseDTO register(AuthRegisterCommandDTO commandDTO){
        //1.构建查询条件
        LambdaQueryWrapper<User> userNameQuery = new LambdaQueryWrapper<>();
        userNameQuery.eq(User::getUsername,commandDTO.getUsername());

        //用户是否存在
        if ((userMapper.selectCount(userNameQuery)>0)){
            throw new BusinessException(ResultCode.USERNAME_EXISTS,HttpStatus.CONFLICT);
        }

        // 检查邮箱是否存在
        LambdaQueryWrapper<User> emailQuery =  new LambdaQueryWrapper<>();
        emailQuery.eq(User::getEmail, commandDTO.getEmail());
        if (userMapper.selectCount(emailQuery) > 0) {
            throw new BusinessException(ResultCode.EMAIL_EXISTS,HttpStatus.CONFLICT);
        }

        //电话是否存在
        LambdaQueryWrapper<User> phoneQuery = new LambdaQueryWrapper<>();
        phoneQuery.eq(User::getPhoneNumber, commandDTO.getPhone());
        if (userMapper.selectCount(phoneQuery) > 0) {
            throw new BusinessException(ResultCode.PHONE_EXISTS,HttpStatus.CONFLICT);
        }

        // 创建用户
        String password = commandDTO.getPassword().trim();
        String encodedPassword = passwordEncoder.encode(password);
        User user = UserConvert.registerCommandToEntity(commandDTO, encodedPassword);

        // 保存用户
        userMapper.insert(user);

        return UserConvert.entityToDetailResponse(user);
    }

    //获取用户信息业务处理
    @Override
    public AuthLoginResponseDTO.UserDetailResponseDTO getUserInfo(Long userId) {
        //1.查询用户
        User user = userMapper.selectById(userId);
        // 2. 软删过滤：已删除用户的 token 不应继续有效
        if (user == null || user.isDeleted()) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST, HttpStatus.NOT_FOUND);
        }
        // 3. 状态校验：被锁定/禁用的账号即使 token 未过期也不能继续访问
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_DISABLED);
        }
        //4.转换用户信息
        return UserConvert.entityToDetailResponse(user);
    }

}
