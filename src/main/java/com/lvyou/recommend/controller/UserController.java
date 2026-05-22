package com.lvyou.recommend.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.lvyou.recommend.common.util.ControllerUtils;
import com.lvyou.recommend.common.util.RequestUtils;
import com.lvyou.recommend.dto.ChangePasswordRequest;
import com.lvyou.recommend.entity.User;
import com.lvyou.recommend.security.AuthSupport;
import com.lvyou.recommend.service.impl.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final AuthSupport authSupport;
    private final UserService userService;

    public UserController(AuthSupport authSupport, UserService userService) {
        this.authSupport = authSupport;
        this.userService = userService;
    }

    @GetMapping("/profile")
    public Map<String, Object> profile(HttpServletRequest request) {
        User user = authSupport.requireAccessUser(request);
        return userService.getProfile(user);
    }

    @PutMapping("/profile")
    public Map<String, Object> updateProfile(HttpServletRequest request, @RequestBody JsonNode payload) {
        User user = authSupport.requireAccessUser(request);
        return userService.updateProfile(user, payload);
    }

    @PostMapping("/avatar")
    public Map<String, Object> avatar(HttpServletRequest request,
                                      @RequestParam(value = "file", required = false) MultipartFile file) {
        User user = authSupport.requireAccessUser(request);
        return userService.uploadAvatar(user, file);
    }

    @PutMapping("/password")
    public Map<String, Object> password(HttpServletRequest request, @RequestBody ChangePasswordRequest payload) {
        User user = authSupport.requireAccessUser(request);
        return userService.changePassword(user, payload);
    }

    @GetMapping("/collections")
    public Map<String, Object> collections(HttpServletRequest request) {
        User user = authSupport.requireAccessUser(request);
        int page = RequestUtils.getInt(request, "page", 1);
        int perPage = RequestUtils.getInt(request, "per_page", 20);
        return userService.getCollections(user, page, perPage);
    }

    @GetMapping("/history/views")
    public Map<String, Object> viewHistory(HttpServletRequest request) {
        User user = authSupport.requireAccessUser(request);
        return userService.getViewHistory(user, ControllerUtils.queryParams(request));
    }

    @GetMapping("/history/likes")
    public Map<String, Object> likeHistory(HttpServletRequest request) {
        User user = authSupport.requireAccessUser(request);
        return userService.getLikeHistory(user, ControllerUtils.queryParams(request));
    }

    @GetMapping("/comments")
    public Map<String, Object> comments(HttpServletRequest request) {
        User user = authSupport.requireAccessUser(request);
        int page = RequestUtils.getInt(request, "page", 1);
        int perPage = RequestUtils.getInt(request, "per_page", 20);
        return userService.getComments(user, page, perPage);
    }

    @GetMapping("/posts")
    public Map<String, Object> posts(HttpServletRequest request) {
        User user = authSupport.requireAccessUser(request);
        int page = RequestUtils.getInt(request, "page", 1);
        int perPage = RequestUtils.getInt(request, "per_page", 20);
        return userService.getPosts(user, page, perPage);
    }
}
