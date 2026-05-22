package com.lvyou.recommend.controller;

import com.lvyou.recommend.common.util.RequestUtils;
import com.lvyou.recommend.dto.AdminBannerRequest;
import com.lvyou.recommend.dto.AdminCategoryRequest;
import com.lvyou.recommend.dto.AdminItemRequest;
import com.lvyou.recommend.dto.AdminSystemConfigRequest;
import com.lvyou.recommend.dto.AdminUserInputRequest;
import com.lvyou.recommend.security.AuthSupport;
import com.lvyou.recommend.service.impl.AdminService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final AuthSupport authSupport;

    public AdminController(AdminService adminService, AuthSupport authSupport) {
        this.adminService = adminService;
        this.authSupport = authSupport;
    }

    @GetMapping("/statistics")
    public Map<String, Object> statistics(HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        return adminService.statistics();
    }

    @GetMapping("/users")
    public Map<String, Object> users(HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        int page = RequestUtils.getInt(request, "page", 1);
        int perPage = RequestUtils.getInt(request, "per_page", 10);
        String search = RequestUtils.getString(request, "search", "");
        return adminService.userList(page, perPage, search);
    }

    @PostMapping("/users")
    public ResponseEntity<Map<String, Object>> createUser(HttpServletRequest request, @RequestBody AdminUserInputRequest payload) {
        authSupport.requireAdminUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createUser(payload));
    }

    @GetMapping("/users/{userId}")
    public Map<String, Object> userDetail(@PathVariable int userId, HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        return adminService.userDetail(userId);
    }

    @PutMapping("/users/{userId}")
    public Map<String, Object> updateUser(@PathVariable int userId,
                                          HttpServletRequest request,
                                          @RequestBody AdminUserInputRequest payload) {
        authSupport.requireAdminUser(request);
        return adminService.updateUser(userId, payload);
    }

    @DeleteMapping("/users/{userId}")
    public Map<String, Object> deleteUser(@PathVariable int userId, HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        return adminService.deleteUser(userId);
    }

    @GetMapping("/categories")
    public Map<String, Object> categories(HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        int page = RequestUtils.getInt(request, "page", 1);
        int perPage = RequestUtils.getInt(request, "per_page", 10);
        String search = RequestUtils.getString(request, "search", "");
        return adminService.categoryList(page, perPage, search);
    }

    @PostMapping("/categories")
    public ResponseEntity<Map<String, Object>> createCategory(HttpServletRequest request, @RequestBody AdminCategoryRequest payload) {
        authSupport.requireAdminUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createCategory(payload));
    }

    @GetMapping("/categories/{categoryId}")
    public Map<String, Object> categoryDetail(@PathVariable int categoryId, HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        return adminService.categoryDetail(categoryId);
    }

    @PutMapping("/categories/{categoryId}")
    public Map<String, Object> updateCategory(@PathVariable int categoryId,
                                              HttpServletRequest request,
                                              @RequestBody AdminCategoryRequest payload) {
        authSupport.requireAdminUser(request);
        return adminService.updateCategory(categoryId, payload);
    }

    @DeleteMapping("/categories/{categoryId}")
    public Map<String, Object> deleteCategory(@PathVariable int categoryId, HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        return adminService.deleteCategory(categoryId);
    }

    @GetMapping("/items")
    public Map<String, Object> items(HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        int page = RequestUtils.getInt(request, "page", 1);
        int perPage = RequestUtils.getInt(request, "per_page", 10);
        String search = RequestUtils.getString(request, "search", "");
        return adminService.itemList(page, perPage, search);
    }

    @PostMapping("/items")
    public ResponseEntity<Map<String, Object>> createItem(HttpServletRequest request, @RequestBody AdminItemRequest payload) {
        authSupport.requireAdminUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createItem(payload));
    }

    @GetMapping("/items/{itemId}")
    public Map<String, Object> itemDetail(@PathVariable int itemId, HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        return adminService.itemDetail(itemId);
    }

    @PutMapping("/items/{itemId}")
    public Map<String, Object> updateItem(@PathVariable int itemId,
                                          HttpServletRequest request,
                                          @RequestBody AdminItemRequest payload) {
        authSupport.requireAdminUser(request);
        return adminService.updateItem(itemId, payload);
    }

    @DeleteMapping("/items/{itemId}")
    public Map<String, Object> deleteItem(@PathVariable int itemId, HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        return adminService.deleteItem(itemId);
    }

    @GetMapping("/comments")
    public Map<String, Object> comments(HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        int page = RequestUtils.getInt(request, "page", 1);
        int perPage = RequestUtils.getInt(request, "per_page", 10);
        String search = RequestUtils.getString(request, "search", "");
        Integer status = RequestUtils.getNullableInt(request, "status");
        return adminService.commentList(page, perPage, search, status);
    }

    @GetMapping("/comments/{commentId}")
    public Map<String, Object> commentDetail(@PathVariable int commentId, HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        return adminService.commentDetail(commentId);
    }

    @PutMapping("/comments/{commentId}")
    public Map<String, Object> updateComment(@PathVariable int commentId,
                                             HttpServletRequest request,
                                             @RequestBody Map<String, Object> payload) {
        authSupport.requireAdminUser(request);
        Integer status = null;
        if (payload.get("status") instanceof Number n) {
            status = n.intValue();
        }
        return adminService.updateComment(commentId, status);
    }

    @DeleteMapping("/comments/{commentId}")
    public Map<String, Object> deleteComment(@PathVariable int commentId, HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        return adminService.deleteComment(commentId);
    }

    @GetMapping("/forum/posts")
    public Map<String, Object> forumPosts(HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        int page = RequestUtils.getInt(request, "page", 1);
        int perPage = RequestUtils.getInt(request, "per_page", 10);
        String search = RequestUtils.getString(request, "search", "");
        Integer status = RequestUtils.getNullableInt(request, "status");
        return adminService.forumPostList(page, perPage, search, status);
    }

    @GetMapping("/forum/posts/{postId}")
    public Map<String, Object> forumPostDetail(@PathVariable int postId, HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        return adminService.forumPostDetail(postId);
    }

    @GetMapping("/forum/posts/{postId}/replies")
    public Map<String, Object> forumPostReplies(@PathVariable int postId, HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        int page = RequestUtils.getInt(request, "page", 1);
        int perPage = RequestUtils.getInt(request, "per_page", 10);
        return adminService.forumPostReplies(postId, page, perPage);
    }

    @PutMapping("/forum/posts/{postId}")
    public Map<String, Object> updateForumPost(@PathVariable int postId,
                                               HttpServletRequest request,
                                               @RequestBody Map<String, Object> payload) {
        authSupport.requireAdminUser(request);
        return adminService.updateForumPost(postId, payload);
    }

    @DeleteMapping("/forum/posts/{postId}")
    public Map<String, Object> deleteForumPost(@PathVariable int postId, HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        return adminService.deleteForumPost(postId);
    }

    @GetMapping("/banners")
    public Map<String, Object> banners(HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        int page = RequestUtils.getInt(request, "page", 1);
        int perPage = RequestUtils.getInt(request, "per_page", 10);
        String search = RequestUtils.getString(request, "search", "");
        Integer status = RequestUtils.getNullableInt(request, "status");
        return adminService.bannerList(page, perPage, search, status);
    }

    @PostMapping("/banners")
    public ResponseEntity<Map<String, Object>> createBanner(HttpServletRequest request, @RequestBody AdminBannerRequest payload) {
        authSupport.requireAdminUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createBanner(payload));
    }

    @GetMapping("/banners/{bannerId}")
    public Map<String, Object> bannerDetail(@PathVariable int bannerId, HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        return adminService.bannerDetail(bannerId);
    }

    @PutMapping("/banners/{bannerId}")
    public Map<String, Object> updateBanner(@PathVariable int bannerId,
                                            HttpServletRequest request,
                                            @RequestBody AdminBannerRequest payload) {
        authSupport.requireAdminUser(request);
        return adminService.updateBanner(bannerId, payload);
    }

    @DeleteMapping("/banners/{bannerId}")
    public Map<String, Object> deleteBanner(@PathVariable int bannerId, HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        return adminService.deleteBanner(bannerId);
    }

    @GetMapping("/system/configs")
    public Map<String, Object> systemConfigs(HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        int page = RequestUtils.getInt(request, "page", 1);
        int perPage = RequestUtils.getInt(request, "per_page", 10);
        String search = RequestUtils.getString(request, "search", "");
        String type = RequestUtils.getString(request, "type", "");
        return adminService.systemConfigList(page, perPage, search, type);
    }

    @PostMapping("/system/configs")
    public ResponseEntity<Map<String, Object>> createSystemConfig(HttpServletRequest request,
                                                                  @RequestBody AdminSystemConfigRequest payload) {
        authSupport.requireAdminUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createSystemConfig(payload));
    }

    @GetMapping("/system/configs/{configId}")
    public Map<String, Object> systemConfigDetail(@PathVariable int configId, HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        return adminService.systemConfigDetail(configId);
    }

    @PutMapping("/system/configs/{configId}")
    public Map<String, Object> updateSystemConfig(@PathVariable int configId,
                                                   HttpServletRequest request,
                                                   @RequestBody AdminSystemConfigRequest payload) {
        authSupport.requireAdminUser(request);
        return adminService.updateSystemConfig(configId, payload);
    }

    @DeleteMapping("/system/configs/{configId}")
    public Map<String, Object> deleteSystemConfig(@PathVariable int configId, HttpServletRequest request) {
        authSupport.requireAdminUser(request);
        return adminService.deleteSystemConfig(configId);
    }

    @PostMapping("/upload")
    public Map<String, Object> upload(HttpServletRequest request,
                                      @RequestParam(value = "file", required = false) MultipartFile file) {
        authSupport.requireAdminUser(request);
        return adminService.upload(file);
    }

    @PostMapping("/upload/multiple")
    public Map<String, Object> uploadMultiple(HttpServletRequest request,
                                              @RequestParam(value = "files", required = false) List<MultipartFile> files) {
        authSupport.requireAdminUser(request);
        return adminService.uploadMultiple(files);
    }
}
