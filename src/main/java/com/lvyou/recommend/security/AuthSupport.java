package com.lvyou.recommend.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lvyou.recommend.common.exception.ApiException;
import com.lvyou.recommend.config.AppProperties;
import com.lvyou.recommend.entity.User;
import com.lvyou.recommend.mapper.UserMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class AuthSupport {

    private final JwtService jwtService;
    private final UserMapper userMapper;
    private final AppProperties appProperties;

    public AuthSupport(JwtService jwtService, UserMapper userMapper, AppProperties appProperties) {
        this.jwtService = jwtService;
        this.userMapper = userMapper;
        this.appProperties = appProperties;
    }

    public User requireAccessUser(HttpServletRequest request) {
        Claims claims = requireClaims(request, "access");
        return requireActiveUserFromClaims(claims);
    }

    public Claims requireAccessClaims(HttpServletRequest request) {
        return requireClaims(request, "access");
    }

    public Claims requireRefreshClaims(HttpServletRequest request) {
        return requireClaims(request, "refresh");
    }

    public User requireAdminUser(HttpServletRequest request) {
        User user = requireAccessUser(request);
        if (!"admin".equals(user.getRole())) {
            throw new ApiException(403, "需要管理员权限");
        }
        return user;
    }

    public User optionalUser(HttpServletRequest request) {
        Claims claims = optionalClaims(request);
        if (claims == null) {
            return null;
        }
        String userId = claims.getSubject();
        if (!StringUtils.hasText(userId)) {
            return null;
        }
        try {
            Integer uid = Integer.parseInt(userId);
            User user = userMapper.selectById(uid);
            if (user == null || user.getStatus() == null || user.getStatus() == 0) {
                return null;
            }
            return user;
        } catch (NumberFormatException ignore) {
            return null;
        }
    }

    public Integer optionalUserId(HttpServletRequest request) {
        User user = optionalUser(request);
        return user == null ? null : user.getId();
    }

    public Map<String, Object> claimsToMap(Claims claims) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : claims.entrySet()) {
            Object value = entry.getValue();
            if (value instanceof java.util.Date date) {
                result.put(entry.getKey(), date.toInstant().getEpochSecond());
            } else {
                result.put(entry.getKey(), value);
            }
        }
        return result;
    }

    private Claims requireClaims(HttpServletRequest request, String requiredType) {
        String token = extractRequiredToken(request);
        Claims claims;
        try {
            claims = jwtService.parseToken(token);
        } catch (ExpiredJwtException e) {
            throw new ApiException(401, "Token has expired");
        } catch (JwtException e) {
            throw new ApiException(401, "Invalid token");
        }

        String type = claims.get("type", String.class);
        if (!requiredType.equals(type)) {
            throw new ApiException(401, "Invalid token");
        }
        return claims;
    }

    private Claims optionalClaims(HttpServletRequest request) {
        String header = request.getHeader(appProperties.getJwt().getHeaderName());
        String token = jwtService.extractToken(header);
        if (!StringUtils.hasText(token)) {
            return null;
        }
        try {
            Claims claims = jwtService.parseToken(token);
            String type = claims.get("type", String.class);
            if (!"access".equals(type)) {
                return null;
            }
            return claims;
        } catch (Exception ignore) {
            return null;
        }
    }

    private String extractRequiredToken(HttpServletRequest request) {
        String header = request.getHeader(appProperties.getJwt().getHeaderName());
        String token = jwtService.extractToken(header);
        if (!StringUtils.hasText(token)) {
            throw new ApiException(401, "Authorization token is missing");
        }
        return token;
    }

    private User requireActiveUserFromClaims(Claims claims) {
        String userId = claims.getSubject();
        if (!StringUtils.hasText(userId)) {
            throw new ApiException(403, "用户不存在或账号已被禁用");
        }
        Integer uid;
        try {
            uid = Integer.parseInt(userId);
        } catch (NumberFormatException e) {
            throw new ApiException(403, "用户不存在或账号已被禁用");
        }

        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getId, uid));
        if (user == null || user.getStatus() == null || user.getStatus() == 0) {
            throw new ApiException(403, "用户不存在或账号已被禁用");
        }
        return user;
    }
}
