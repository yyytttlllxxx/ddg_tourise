package com.lvyou.recommend.controller;

import com.lvyou.recommend.common.util.RequestUtils;
import com.lvyou.recommend.dto.ForumPostCreateRequest;
import com.lvyou.recommend.dto.ForumReplyCreateRequest;
import com.lvyou.recommend.entity.User;
import com.lvyou.recommend.security.AuthSupport;
import com.lvyou.recommend.service.impl.ForumService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/forum")
public class ForumController {

    private final ForumService forumService;
    private final AuthSupport authSupport;

    public ForumController(ForumService forumService, AuthSupport authSupport) {
        this.forumService = forumService;
        this.authSupport = authSupport;
    }

    @GetMapping("/posts")
    public Map<String, Object> posts(HttpServletRequest request) {
        int page = RequestUtils.getInt(request, "page", 1);
        int perPage = RequestUtils.getInt(request, "per_page", 20);
        String sort = RequestUtils.getString(request, "sort", "latest");
        Integer userId = authSupport.optionalUserId(request);
        return forumService.getPosts(page, perPage, sort, userId);
    }

    @PostMapping("/posts")
    public ResponseEntity<Map<String, Object>> createPost(HttpServletRequest request,
                                                          @RequestBody ForumPostCreateRequest payload) {
        User user = authSupport.requireAccessUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(forumService.createPost(user, payload));
    }

    @GetMapping("/posts/{postId}")
    public Map<String, Object> postDetail(@PathVariable int postId, HttpServletRequest request) {
        Integer userId = authSupport.optionalUserId(request);
        return forumService.getPostDetail(postId, userId);
    }

    @PutMapping("/posts/{postId}")
    public Map<String, Object> updatePost(@PathVariable int postId,
                                          HttpServletRequest request,
                                          @RequestBody ForumPostCreateRequest payload) {
        User user = authSupport.requireAccessUser(request);
        return forumService.updatePost(postId, user, payload);
    }

    @DeleteMapping("/posts/{postId}")
    public Map<String, Object> deletePost(@PathVariable int postId, HttpServletRequest request) {
        User user = authSupport.requireAccessUser(request);
        return forumService.deletePost(postId, user);
    }

    @GetMapping("/posts/{postId}/replies")
    public Map<String, Object> replies(@PathVariable int postId, HttpServletRequest request) {
        int page = RequestUtils.getInt(request, "page", 1);
        int perPage = RequestUtils.getInt(request, "per_page", 20);
        return forumService.getReplies(postId, page, perPage);
    }

    @PostMapping("/posts/{postId}/replies")
    public ResponseEntity<Map<String, Object>> createReply(@PathVariable int postId,
                                                           HttpServletRequest request,
                                                           @RequestBody ForumReplyCreateRequest payload) {
        User user = authSupport.requireAccessUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(forumService.createReply(postId, user, payload));
    }

    @PostMapping("/posts/{postId}/like")
    public Map<String, Object> likePost(@PathVariable int postId, HttpServletRequest request) {
        User user = authSupport.requireAccessUser(request);
        return forumService.likePost(postId, user);
    }

    @DeleteMapping("/posts/{postId}/like")
    public Map<String, Object> unlikePost(@PathVariable int postId, HttpServletRequest request) {
        User user = authSupport.requireAccessUser(request);
        return forumService.unlikePost(postId, user);
    }

    @PostMapping("/replies/{replyId}/like")
    public Map<String, Object> likeReply(@PathVariable int replyId, HttpServletRequest request) {
        User user = authSupport.requireAccessUser(request);
        return forumService.likeReply(replyId, user);
    }

    @GetMapping("/my-posts")
    public Map<String, Object> myPosts(HttpServletRequest request) {
        User user = authSupport.requireAccessUser(request);
        int page = RequestUtils.getInt(request, "page", 1);
        int perPage = RequestUtils.getInt(request, "per_page", 20);
        return forumService.myPosts(user, page, perPage);
    }
}
