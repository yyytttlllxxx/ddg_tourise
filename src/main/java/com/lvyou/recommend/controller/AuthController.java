package com.lvyou.recommend.controller;

import com.lvyou.recommend.dto.LoginRequest;
import com.lvyou.recommend.dto.RegisterRequest;
import com.lvyou.recommend.security.AuthSupport;
import com.lvyou.recommend.service.impl.AuthService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthSupport authSupport;

    public AuthController(AuthService authService, AuthSupport authSupport) {
        this.authService = authService;
        this.authSupport = authSupport;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(HttpServletRequest request) {
        authSupport.requireAccessUser(request);
        return authService.logout();
    }

    @PostMapping("/refresh")
    public Map<String, Object> refresh(HttpServletRequest request) {
        Claims claims = authSupport.requireRefreshClaims(request);
        return authService.refresh(claims);
    }

    @GetMapping("/test")
    public Map<String, Object> testGet(HttpServletRequest request) {
        Claims claims = authSupport.requireAccessClaims(request);
        Map<String, Object> result = authService.testToken(claims, false);
        result.put("jwt_data", authSupport.claimsToMap(claims));
        return result;
    }

    @PostMapping("/test")
    public Map<String, Object> testPost(HttpServletRequest request) {
        Claims claims = authSupport.requireAccessClaims(request);
        Map<String, Object> result = authService.testToken(claims, true);
        result.put("jwt_data", authSupport.claimsToMap(claims));
        return result;
    }
}
