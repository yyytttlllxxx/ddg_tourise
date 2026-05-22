package com.lvyou.recommend.controller;

import com.lvyou.recommend.common.util.RequestUtils;
import com.lvyou.recommend.entity.User;
import com.lvyou.recommend.security.AuthSupport;
import com.lvyou.recommend.service.impl.RecommendService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/recommend")
public class RecommendController {

    private final RecommendService recommendService;
    private final AuthSupport authSupport;

    public RecommendController(RecommendService recommendService, AuthSupport authSupport) {
        this.recommendService = recommendService;
        this.authSupport = authSupport;
    }

    @GetMapping("/personalized")
    public Map<String, Object> personalized(HttpServletRequest request) {
        User user = authSupport.requireAccessUser(request);
        int page = RequestUtils.getInt(request, "page", 1);
        int perPage = RequestUtils.getInt(request, "per_page", 20);
        return recommendService.personalized(user, page, perPage);
    }

    @GetMapping("/item-based/{itemId}")
    public Map<String, Object> itemBased(@PathVariable int itemId) {
        return recommendService.itemBased(itemId);
    }

    @GetMapping("/popular")
    public Map<String, Object> popular(HttpServletRequest request) {
        Integer categoryId = RequestUtils.getNullableInt(request, "category_id");
        int limit = RequestUtils.getInt(request, "limit", 20);
        return recommendService.popular(categoryId, limit);
    }

    @GetMapping("/new")
    public Map<String, Object> newest(HttpServletRequest request) {
        int limit = RequestUtils.getInt(request, "limit", 20);
        return recommendService.newest(limit);
    }
}
