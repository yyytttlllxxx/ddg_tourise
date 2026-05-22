package com.lvyou.recommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lvyou.recommend.common.exception.ApiException;
import com.lvyou.recommend.config.AppProperties;
import com.lvyou.recommend.dto.LoginRequest;
import com.lvyou.recommend.dto.RegisterRequest;
import com.lvyou.recommend.entity.User;
import com.lvyou.recommend.mapper.UserMapper;
import com.lvyou.recommend.security.JwtService;
import com.lvyou.recommend.security.PasswordHashUtils;
import io.jsonwebtoken.Claims;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AuthService {

    private final UserMapper userMapper;
    private final JwtService jwtService;
    private final AppProperties appProperties;

    public AuthService(UserMapper userMapper, JwtService jwtService, AppProperties appProperties) {
        this.userMapper = userMapper;
        this.jwtService = jwtService;
        this.appProperties = appProperties;
    }

    public Map<String, Object> register(RegisterRequest request) {
        String username = trim(request.getUsername());
        String password = request.getPassword() == null ? "" : request.getPassword();
        String email = trim(request.getEmail());
        String nickname = trim(request.getNickname());
        String phone = trim(request.getPhone());

        if (!StringUtils.hasText(username) || !StringUtils.hasText(password) || !StringUtils.hasText(email)) {
            throw new ApiException(400, "用户名、密码和邮箱不能为空");
        }

        if (!com.lvyou.recommend.common.util.ValidationUtils.validateUsername(username)) {
            throw new ApiException(400, "用户名格式错误，只能包含字母、数字和下划线，长度3-50");
        }

        if (!com.lvyou.recommend.common.util.ValidationUtils.validateEmail(email)) {
            throw new ApiException(400, "邮箱格式错误");
        }

        if (password.length() < 6) {
            throw new ApiException(400, "密码长度至少6位");
        }

        User existsUsername = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (existsUsername != null) {
            throw new ApiException(400, "用户名已存在");
        }

        User existsEmail = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getEmail, email));
        if (existsEmail != null) {
            throw new ApiException(400, "邮箱已被注册");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(PasswordHashUtils.generatePasswordHash(password));
        user.setEmail(email);
        user.setNickname(StringUtils.hasText(nickname) ? nickname : username);
        user.setPhone(phone);
        user.setRole("user");
        user.setStatus(1);
        user.setGender(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        userMapper.insert(user);

        String userId = String.valueOf(user.getId());
        String accessToken = jwtService.createAccessToken(userId, user.getRole(), false);
        String refreshToken = jwtService.createRefreshToken(userId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "注册成功");
        result.put("access_token", accessToken);
        result.put("refresh_token", refreshToken);
        result.put("user", user.toDict(false, appProperties.getAvatarDefault()));
        return result;
    }

    public Map<String, Object> login(LoginRequest request) {
        String username = trim(request.getUsername());
        String password = request.getPassword() == null ? "" : request.getPassword();

        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new ApiException(400, "用户名和密码不能为空");
        }

        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
            .and(wrapper -> wrapper.eq(User::getUsername, username).or().eq(User::getEmail, username))
            .last("LIMIT 1"));

        if (user == null || !PasswordHashUtils.checkPasswordHash(user.getPassword(), password)) {
            throw new ApiException(401, "用户名或密码错误");
        }

        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new ApiException(403, "账号已被禁用");
        }

        user.setLastLogin(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);

        String userId = String.valueOf(user.getId());
        String accessToken = jwtService.createAccessToken(userId, user.getRole(), true);
        String refreshToken = jwtService.createRefreshToken(userId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "登录成功");
        result.put("access_token", accessToken);
        result.put("refresh_token", refreshToken);
        result.put("user", user.toDict(true, appProperties.getAvatarDefault()));
        return result;
    }

    public Map<String, Object> logout() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "登出成功");
        return result;
    }

    public Map<String, Object> refresh(Claims claims) {
        Integer userId;
        try {
            userId = Integer.parseInt(claims.getSubject());
        } catch (Exception e) {
            throw new ApiException(401, "用户不存在或已被禁用");
        }

        User user = userMapper.selectById(userId);
        if (user == null || user.getStatus() == null || user.getStatus() == 0) {
            throw new ApiException(401, "用户不存在或已被禁用");
        }

        String accessToken = jwtService.createAccessToken(String.valueOf(userId), user.getRole(), true);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "Token刷新成功");
        result.put("access_token", accessToken);
        result.put("refresh_token", null);

        Map<String, Object> userData = new LinkedHashMap<>();
        userData.put("id", null);
        userData.put("username", null);
        userData.put("email", null);
        userData.put("nickname", null);
        userData.put("role", null);
        userData.put("created_at", null);
        result.put("user", userData);
        return result;
    }

    public Map<String, Object> testToken(Claims claims, boolean post) {
        Integer userId = Integer.parseInt(claims.getSubject());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", post ? "Token有效 (POST)" : "Token有效");
        result.put("user_id", userId);
        result.put("jwt_data", claims);
        return result;
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
