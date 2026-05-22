package com.lvyou.recommend.controller;

import com.lvyou.recommend.common.util.ControllerUtils;
import com.lvyou.recommend.common.util.RequestUtils;
import com.lvyou.recommend.dto.ItemCommentRequest;
import com.lvyou.recommend.dto.RateRequest;
import com.lvyou.recommend.entity.User;
import com.lvyou.recommend.security.AuthSupport;
import com.lvyou.recommend.service.impl.ItemService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService itemService;
    private final AuthSupport authSupport;

    public ItemController(ItemService itemService, AuthSupport authSupport) {
        this.itemService = itemService;
        this.authSupport = authSupport;
    }

    @GetMapping("")
    public Map<String, Object> list(HttpServletRequest request) {
        return itemService.listItems(ControllerUtils.queryParams(request));
    }

    @GetMapping("/{itemId}")
    public Map<String, Object> detail(@PathVariable int itemId, HttpServletRequest request) {
        User user = authSupport.optionalUser(request);
        return itemService.getItemDetail(itemId, user);
    }

    @PostMapping("/{itemId}/view")
    public Map<String, Object> view(@PathVariable int itemId, HttpServletRequest request) {
        User user = authSupport.optionalUser(request);
        return itemService.recordView(itemId, user);
    }

    @PostMapping("/{itemId}/like")
    public Map<String, Object> like(@PathVariable int itemId, HttpServletRequest request) {
        User user = authSupport.requireAccessUser(request);
        return itemService.likeItem(itemId, user);
    }

    @DeleteMapping("/{itemId}/unlike")
    public Map<String, Object> unlike(@PathVariable int itemId, HttpServletRequest request) {
        User user = authSupport.requireAccessUser(request);
        return itemService.unlikeItem(itemId, user);
    }

    @PostMapping("/{itemId}/collect")
    public Map<String, Object> collect(@PathVariable int itemId, HttpServletRequest request) {
        User user = authSupport.requireAccessUser(request);
        return itemService.collectItem(itemId, user);
    }

    @DeleteMapping("/{itemId}/uncollect")
    public Map<String, Object> uncollect(@PathVariable int itemId, HttpServletRequest request) {
        User user = authSupport.requireAccessUser(request);
        return itemService.uncollectItem(itemId, user);
    }

    @PostMapping("/{itemId}/rate")
    public Map<String, Object> rate(@PathVariable int itemId,
                                    HttpServletRequest request,
                                    @RequestBody RateRequest payload) {
        User user = authSupport.requireAccessUser(request);
        return itemService.rateItem(itemId, user, payload);
    }

    @GetMapping("/{itemId}/comments")
    public Map<String, Object> comments(@PathVariable int itemId, HttpServletRequest request) {
        int page = RequestUtils.getInt(request, "page", 1);
        int perPage = RequestUtils.getInt(request, "per_page", 20);
        return itemService.getItemComments(itemId, page, perPage);
    }

    @PostMapping("/{itemId}/comments")
    public ResponseEntity<Map<String, Object>> comment(@PathVariable int itemId,
                                                       HttpServletRequest request,
                                                       @RequestBody ItemCommentRequest payload) {
        User user = authSupport.requireAccessUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(itemService.addItemComment(itemId, user, payload));
    }

    @GetMapping("/search")
    public Map<String, Object> search(HttpServletRequest request) {
        return itemService.searchItems(ControllerUtils.queryParams(request));
    }

    @GetMapping("/hot")
    public Map<String, Object> hot(HttpServletRequest request) {
        int limit = RequestUtils.getInt(request, "limit", 10);
        return itemService.hotItems(limit);
    }

    @GetMapping("/categories")
    public Map<String, Object> categories() {
        return itemService.categoryList();
    }

    @GetMapping("/categories/{categoryId}/items")
    public Map<String, Object> categoryItems(@PathVariable int categoryId, HttpServletRequest request) {
        int page = RequestUtils.getInt(request, "page", 1);
        int perPage = RequestUtils.getInt(request, "per_page", 20);
        return itemService.categoryItems(categoryId, page, perPage);
    }

    @GetMapping("/banners")
    public Map<String, Object> banners() {
        return itemService.bannerList();
    }
}
