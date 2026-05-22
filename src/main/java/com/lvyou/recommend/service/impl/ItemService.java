package com.lvyou.recommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lvyou.recommend.common.exception.ApiException;
import com.lvyou.recommend.common.util.DateUtils;
import com.lvyou.recommend.dto.ItemCommentRequest;
import com.lvyou.recommend.dto.RateRequest;
import com.lvyou.recommend.entity.Banner;
import com.lvyou.recommend.entity.Category;
import com.lvyou.recommend.entity.Comment;
import com.lvyou.recommend.entity.Item;
import com.lvyou.recommend.entity.User;
import com.lvyou.recommend.entity.UserBehavior;
import com.lvyou.recommend.entity.UserCollection;
import com.lvyou.recommend.entity.UserLike;
import com.lvyou.recommend.entity.UserRating;
import com.lvyou.recommend.mapper.BannerMapper;
import com.lvyou.recommend.mapper.CategoryMapper;
import com.lvyou.recommend.mapper.CommentMapper;
import com.lvyou.recommend.mapper.ItemMapper;
import com.lvyou.recommend.mapper.UserBehaviorMapper;
import com.lvyou.recommend.mapper.UserCollectionMapper;
import com.lvyou.recommend.mapper.UserLikeMapper;
import com.lvyou.recommend.mapper.UserRatingMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ItemService {

    private final ItemMapper itemMapper;
    private final CategoryMapper categoryMapper;
    private final UserBehaviorMapper userBehaviorMapper;
    private final UserLikeMapper userLikeMapper;
    private final UserCollectionMapper userCollectionMapper;
    private final UserRatingMapper userRatingMapper;
    private final CommentMapper commentMapper;
    private final BannerMapper bannerMapper;
    private final CommonLookupService commonLookupService;

    public ItemService(ItemMapper itemMapper,
                       CategoryMapper categoryMapper,
                       UserBehaviorMapper userBehaviorMapper,
                       UserLikeMapper userLikeMapper,
                       UserCollectionMapper userCollectionMapper,
                       UserRatingMapper userRatingMapper,
                       CommentMapper commentMapper,
                       BannerMapper bannerMapper,
                       CommonLookupService commonLookupService) {
        this.itemMapper = itemMapper;
        this.categoryMapper = categoryMapper;
        this.userBehaviorMapper = userBehaviorMapper;
        this.userLikeMapper = userLikeMapper;
        this.userCollectionMapper = userCollectionMapper;
        this.userRatingMapper = userRatingMapper;
        this.commentMapper = commentMapper;
        this.bannerMapper = bannerMapper;
        this.commonLookupService = commonLookupService;
    }

    public Map<String, Object> listItems(Map<String, String> params) {
        int page = Math.max(1, parseInt(params.get("page"), 1));
        int perPage = Math.max(1, parseInt(params.get("per_page"), 20));

        Integer categoryId = parseNullableInt(params.get("category_id"));
        String keyword = trim(params.get("keyword"));
        String dateFilter = trim(params.get("date_filter"));
        String dateFromRaw = trim(params.get("date_from"));
        String dateToRaw = trim(params.get("date_to"));
        Double priceMin = parseNullableDouble(params.get("price_min"));
        Double priceMax = parseNullableDouble(params.get("price_max"));
        String sort = trim(params.getOrDefault("sort", "created"));
        String order = trim(params.getOrDefault("order", "desc")).toLowerCase(Locale.ROOT);

        if (!"asc".equals(order) && !"desc".equals(order)) {
            order = "desc";
        }

        LambdaQueryWrapper<Item> wrapper = new LambdaQueryWrapper<Item>()
            .eq(Item::getStatus, 1);

        if (categoryId != null) {
            wrapper.eq(Item::getCategoryId, categoryId);
        }

        if (StringUtils.hasText(keyword)) {
            wrapper.like(Item::getName, keyword);
        }

        LocalDateTime now = LocalDateTime.now();
        if (StringUtils.hasText(dateFilter)) {
            LocalDateTime start = null;
            switch (dateFilter) {
                case "today" -> start = now.toLocalDate().atStartOfDay();
                case "week" -> start = now.minusDays(7);
                case "month" -> start = now.minusDays(30);
                case "year" -> start = now.minusDays(365);
                default -> {
                }
            }
            if (start != null) {
                wrapper.ge(Item::getCreatedAt, start);
            }
        }

        LocalDate dateFrom = DateUtils.parseDate(dateFromRaw);
        if (dateFrom != null) {
            wrapper.ge(Item::getCreatedAt, dateFrom.atStartOfDay());
        }

        LocalDate dateTo = DateUtils.parseDate(dateToRaw);
        if (dateTo != null) {
            wrapper.lt(Item::getCreatedAt, dateTo.plusDays(1).atStartOfDay());
        }

        if (priceMin != null) {
            wrapper.ge(Item::getPrice, BigDecimal.valueOf(priceMin));
        }
        if (priceMax != null) {
            wrapper.le(Item::getPrice, BigDecimal.valueOf(priceMax));
        }

        applyItemSort(wrapper, sort, order, true);

        Page<Item> resultPage = itemMapper.selectPage(new Page<>(page, perPage), wrapper);
        Map<Integer, String> categoryNameMap = commonLookupService.categoryNameMap(
            resultPage.getRecords().stream().map(Item::getCategoryId).collect(Collectors.toSet())
        );

        List<Map<String, Object>> items = resultPage.getRecords().stream()
            .map(item -> item.toDict(false, categoryNameMap.get(item.getCategoryId())))
            .collect(Collectors.toList());

        Map<String, Object> filters = new LinkedHashMap<>();
        filters.put("category_id", categoryId);
        filters.put("keyword", keyword);
        filters.put("date_filter", dateFilter);
        filters.put("date_from", dateFromRaw);
        filters.put("date_to", dateToRaw);
        filters.put("price_min", priceMin);
        filters.put("price_max", priceMax);

        Map<String, Object> sortInfo = new LinkedHashMap<>();
        sortInfo.put("field", sort);
        sortInfo.put("order", order);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("items", items);
        response.put("total", resultPage.getTotal());
        response.put("page", page);
        response.put("per_page", perPage);
        response.put("pages", resultPage.getPages());
        response.put("filters", filters);
        response.put("sort", sortInfo);
        return response;
    }

    public Map<String, Object> getItemDetail(int itemId, User optionalUser) {
        Item item = itemMapper.selectById(itemId);
        if (item == null || item.getStatus() == null || item.getStatus() == 0) {
            throw new ApiException(404, "物品不存在");
        }

        String categoryName = commonLookupService.categoryName(item.getCategoryId());
        Map<String, Object> result = item.toDict(false, categoryName);
        result.put("is_liked", false);
        result.put("is_collected", false);
        result.put("user_rating", 0);

        if (optionalUser != null) {
            boolean isLiked = userLikeMapper.selectCount(new LambdaQueryWrapper<UserLike>()
                .eq(UserLike::getUserId, optionalUser.getId())
                .eq(UserLike::getItemId, itemId)) > 0;
            boolean isCollected = userCollectionMapper.selectCount(new LambdaQueryWrapper<UserCollection>()
                .eq(UserCollection::getUserId, optionalUser.getId())
                .eq(UserCollection::getItemId, itemId)) > 0;
            UserRating rating = userRatingMapper.selectOne(new LambdaQueryWrapper<UserRating>()
                .eq(UserRating::getUserId, optionalUser.getId())
                .eq(UserRating::getItemId, itemId)
                .last("LIMIT 1"));

            result.put("is_liked", isLiked);
            result.put("is_collected", isCollected);
            result.put("user_rating", rating == null ? 0 : rating.getRating());
        }

        return result;
    }

    @Transactional
    public Map<String, Object> recordView(int itemId, User optionalUser) {
        Item item = itemMapper.selectById(itemId);
        if (item == null || item.getStatus() == null || item.getStatus() == 0) {
            throw new ApiException(404, "物品不存在");
        }

        item.setViewCount((item.getViewCount() == null ? 0 : item.getViewCount()) + 1);
        item.updateHotScore();
        item.setUpdatedAt(LocalDateTime.now());
        itemMapper.updateById(item);

        if (optionalUser != null) {
            UserBehavior behavior = new UserBehavior();
            behavior.setUserId(optionalUser.getId());
            behavior.setItemId(itemId);
            behavior.setBehaviorType("view");
            behavior.setCreatedAt(LocalDateTime.now());
            userBehaviorMapper.insert(behavior);
        }

        return message("浏览记录成功");
    }

    @Transactional
    public Map<String, Object> likeItem(int itemId, User user) {
        Item item = itemMapper.selectById(itemId);
        if (item == null || item.getStatus() == null || item.getStatus() == 0) {
            throw new ApiException(404, "物品不存在");
        }

        UserLike existing = userLikeMapper.selectOne(new LambdaQueryWrapper<UserLike>()
            .eq(UserLike::getUserId, user.getId())
            .eq(UserLike::getItemId, itemId)
            .last("LIMIT 1"));
        if (existing != null) {
            throw new ApiException(400, "已经点赞过了");
        }

        UserLike like = new UserLike();
        like.setUserId(user.getId());
        like.setItemId(itemId);
        like.setCreatedAt(LocalDateTime.now());
        userLikeMapper.insert(like);

        UserBehavior behavior = new UserBehavior();
        behavior.setUserId(user.getId());
        behavior.setItemId(itemId);
        behavior.setBehaviorType("like");
        behavior.setCreatedAt(LocalDateTime.now());
        userBehaviorMapper.insert(behavior);

        item.setLikeCount((item.getLikeCount() == null ? 0 : item.getLikeCount()) + 1);
        item.updateHotScore();
        item.setUpdatedAt(LocalDateTime.now());
        itemMapper.updateById(item);

        Map<String, Object> response = message("点赞成功");
        response.put("like_count", item.getLikeCount());
        return response;
    }

    @Transactional
    public Map<String, Object> unlikeItem(int itemId, User user) {
        Item item = itemMapper.selectById(itemId);
        if (item == null) {
            throw new ApiException(404, "物品不存在");
        }

        UserLike like = userLikeMapper.selectOne(new LambdaQueryWrapper<UserLike>()
            .eq(UserLike::getUserId, user.getId())
            .eq(UserLike::getItemId, itemId)
            .last("LIMIT 1"));

        if (like == null) {
            throw new ApiException(400, "还没有点赞");
        }

        userLikeMapper.deleteById(like.getId());

        int nextLikeCount = Math.max(0, (item.getLikeCount() == null ? 0 : item.getLikeCount()) - 1);
        item.setLikeCount(nextLikeCount);
        item.updateHotScore();
        item.setUpdatedAt(LocalDateTime.now());
        itemMapper.updateById(item);

        Map<String, Object> response = message("取消点赞成功");
        response.put("like_count", item.getLikeCount());
        return response;
    }

    @Transactional
    public Map<String, Object> collectItem(int itemId, User user) {
        Item item = itemMapper.selectById(itemId);
        if (item == null || item.getStatus() == null || item.getStatus() == 0) {
            throw new ApiException(404, "物品不存在");
        }

        UserCollection existing = userCollectionMapper.selectOne(new LambdaQueryWrapper<UserCollection>()
            .eq(UserCollection::getUserId, user.getId())
            .eq(UserCollection::getItemId, itemId)
            .last("LIMIT 1"));
        if (existing != null) {
            throw new ApiException(400, "已经收藏过了");
        }

        UserCollection collection = new UserCollection();
        collection.setUserId(user.getId());
        collection.setItemId(itemId);
        collection.setCreatedAt(LocalDateTime.now());
        userCollectionMapper.insert(collection);

        UserBehavior behavior = new UserBehavior();
        behavior.setUserId(user.getId());
        behavior.setItemId(itemId);
        behavior.setBehaviorType("collect");
        behavior.setCreatedAt(LocalDateTime.now());
        userBehaviorMapper.insert(behavior);

        item.setCollectCount((item.getCollectCount() == null ? 0 : item.getCollectCount()) + 1);
        item.updateHotScore();
        item.setUpdatedAt(LocalDateTime.now());
        itemMapper.updateById(item);

        Map<String, Object> response = message("收藏成功");
        response.put("collect_count", item.getCollectCount());
        return response;
    }

    @Transactional
    public Map<String, Object> uncollectItem(int itemId, User user) {
        Item item = itemMapper.selectById(itemId);
        if (item == null) {
            throw new ApiException(404, "物品不存在");
        }

        UserCollection collection = userCollectionMapper.selectOne(new LambdaQueryWrapper<UserCollection>()
            .eq(UserCollection::getUserId, user.getId())
            .eq(UserCollection::getItemId, itemId)
            .last("LIMIT 1"));

        if (collection == null) {
            throw new ApiException(400, "还没有收藏");
        }

        userCollectionMapper.deleteById(collection.getId());

        int nextCount = Math.max(0, (item.getCollectCount() == null ? 0 : item.getCollectCount()) - 1);
        item.setCollectCount(nextCount);
        item.updateHotScore();
        item.setUpdatedAt(LocalDateTime.now());
        itemMapper.updateById(item);

        Map<String, Object> response = message("取消收藏成功");
        response.put("collect_count", item.getCollectCount());
        return response;
    }

    @Transactional
    public Map<String, Object> rateItem(int itemId, User user, RateRequest request) {
        Item item = itemMapper.selectById(itemId);
        if (item == null || item.getStatus() == null || item.getStatus() == 0) {
            throw new ApiException(404, "物品不存在");
        }

        Integer ratingValue = request.getRating();
        if (ratingValue == null || ratingValue < 1 || ratingValue > 5) {
            throw new ApiException(400, "评分必须是1-5的整数");
        }

        UserRating rating = userRatingMapper.selectOne(new LambdaQueryWrapper<UserRating>()
            .eq(UserRating::getUserId, user.getId())
            .eq(UserRating::getItemId, itemId)
            .last("LIMIT 1"));

        LocalDateTime now = LocalDateTime.now();
        if (rating != null) {
            rating.setRating(ratingValue);
            rating.setUpdatedAt(now);
            userRatingMapper.updateById(rating);
        } else {
            UserRating newRating = new UserRating();
            newRating.setUserId(user.getId());
            newRating.setItemId(itemId);
            newRating.setRating(ratingValue);
            newRating.setCreatedAt(now);
            newRating.setUpdatedAt(now);
            userRatingMapper.insert(newRating);
        }

        UserBehavior behavior = new UserBehavior();
        behavior.setUserId(user.getId());
        behavior.setItemId(itemId);
        behavior.setBehaviorType("rate");
        behavior.setRating(ratingValue);
        behavior.setCreatedAt(now);
        userBehaviorMapper.insert(behavior);

        List<UserRating> allRatings = userRatingMapper.selectList(new LambdaQueryWrapper<UserRating>().eq(UserRating::getItemId, itemId));
        BigDecimal avg = allRatings.stream()
            .map(UserRating::getRating)
            .filter(v -> v != null)
            .map(BigDecimal::valueOf)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (!allRatings.isEmpty()) {
            avg = avg.divide(BigDecimal.valueOf(allRatings.size()), 2, RoundingMode.HALF_UP);
        }
        item.setAvgRating(allRatings.isEmpty() ? BigDecimal.ZERO : avg);
        item.setUpdatedAt(now);
        itemMapper.updateById(item);

        Map<String, Object> response = message("评分成功");
        response.put("avg_rating", item.getAvgRating() == null ? 0D : item.getAvgRating().doubleValue());
        return response;
    }

    public Map<String, Object> getItemComments(int itemId, int page, int perPage) {
        Item item = itemMapper.selectById(itemId);
        if (item == null || item.getStatus() == null || item.getStatus() == 0) {
            throw new ApiException(404, "物品不存在");
        }

        Page<Comment> p = new Page<>(page, perPage);
        Page<Comment> roots = commentMapper.selectPage(p, new LambdaQueryWrapper<Comment>()
            .eq(Comment::getItemId, itemId)
            .isNull(Comment::getParentId)
            .eq(Comment::getStatus, 1)
            .orderByDesc(Comment::getCreatedAt));

        List<Comment> rootList = roots.getRecords();
        Set<Integer> rootIds = rootList.stream().map(Comment::getId).collect(Collectors.toSet());

        List<Comment> replies = rootIds.isEmpty()
            ? List.of()
            : commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                .in(Comment::getParentId, rootIds)
                .eq(Comment::getStatus, 1)
                .orderByAsc(Comment::getCreatedAt));

        Map<Integer, List<Comment>> replyGroup = replies.stream().collect(Collectors.groupingBy(Comment::getParentId));

        Set<Integer> userIds = new java.util.HashSet<>();
        rootList.forEach(c -> userIds.add(c.getUserId()));
        replies.forEach(c -> userIds.add(c.getUserId()));
        Map<Integer, Map<String, Object>> userMap = commonLookupService.userDictMap(userIds, false);

        List<Map<String, Object>> items = new ArrayList<>();
        for (Comment root : rootList) {
            List<Map<String, Object>> replyItems = replyGroup.getOrDefault(root.getId(), List.of()).stream()
                .map(reply -> reply.toDict(userMap.get(reply.getUserId()), null))
                .collect(Collectors.toList());
            items.add(root.toDict(userMap.get(root.getUserId()), replyItems));
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("items", items);
        response.put("total", roots.getTotal());
        response.put("page", page);
        response.put("per_page", perPage);
        response.put("pages", roots.getPages());
        return response;
    }

    @Transactional
    public Map<String, Object> addItemComment(int itemId, User user, ItemCommentRequest request) {
        Item item = itemMapper.selectById(itemId);
        if (item == null || item.getStatus() == null || item.getStatus() == 0) {
            throw new ApiException(404, "物品不存在");
        }

        String content = request.getContent() == null ? "" : request.getContent().trim();
        Integer parentId = request.getParentId();

        if (!StringUtils.hasText(content)) {
            throw new ApiException(400, "评论内容不能为空");
        }

        if (content.length() > 500) {
            throw new ApiException(400, "评论内容不能超过500字");
        }

        if (parentId != null) {
            Comment parent = commentMapper.selectById(parentId);
            if (parent == null || !parent.getItemId().equals(itemId)) {
                throw new ApiException(404, "回复的评论不存在");
            }
        }

        LocalDateTime now = LocalDateTime.now();

        Comment comment = new Comment();
        comment.setUserId(user.getId());
        comment.setItemId(itemId);
        comment.setContent(content);
        comment.setParentId(parentId);
        comment.setLikeCount(0);
        comment.setStatus(1);
        comment.setCreatedAt(now);
        comment.setUpdatedAt(now);
        commentMapper.insert(comment);

        UserBehavior behavior = new UserBehavior();
        behavior.setUserId(user.getId());
        behavior.setItemId(itemId);
        behavior.setBehaviorType("comment");
        behavior.setCreatedAt(now);
        userBehaviorMapper.insert(behavior);

        item.setCommentCount((item.getCommentCount() == null ? 0 : item.getCommentCount()) + 1);
        item.updateHotScore();
        item.setUpdatedAt(now);
        itemMapper.updateById(item);

        Map<String, Object> response = message("评论成功");
        response.put("comment", comment.toDict(commonLookupService.userDict(user.getId(), false), null));
        return response;
    }

    public Map<String, Object> searchItems(Map<String, String> params) {
        String q = trim(params.get("q"));
        Integer categoryId = parseNullableInt(params.get("category_id"));
        Double priceMin = parseNullableDouble(params.get("price_min"));
        Double priceMax = parseNullableDouble(params.get("price_max"));
        Double minRating = parseNullableDouble(params.get("min_rating"));
        String sort = trim(params.getOrDefault("sort", "relevance"));
        String order = trim(params.getOrDefault("order", "desc")).toLowerCase(Locale.ROOT);
        int page = Math.max(1, parseInt(params.get("page"), 1));
        int perPage = Math.max(1, parseInt(params.get("per_page"), 20));

        LambdaQueryWrapper<Item> wrapper = new LambdaQueryWrapper<Item>().eq(Item::getStatus, 1);

        if (StringUtils.hasText(q)) {
            wrapper.like(Item::getName, q);
        }

        if (categoryId != null) {
            wrapper.eq(Item::getCategoryId, categoryId);
        }

        if (minRating != null) {
            wrapper.ge(Item::getAvgRating, BigDecimal.valueOf(minRating));
        }

        if (priceMin != null) {
            wrapper.ge(Item::getPrice, BigDecimal.valueOf(priceMin));
        }

        if (priceMax != null) {
            wrapper.le(Item::getPrice, BigDecimal.valueOf(priceMax));
        }

        if ("relevance".equals(sort) && StringUtils.hasText(q)) {
            wrapper.orderByDesc(Item::getHotScore);
        } else {
            applySearchSort(wrapper, sort, order);
        }

        Page<Item> resultPage = itemMapper.selectPage(new Page<>(page, perPage), wrapper);
        Map<Integer, String> categoryNameMap = commonLookupService.categoryNameMap(
            resultPage.getRecords().stream().map(Item::getCategoryId).collect(Collectors.toSet())
        );

        List<Map<String, Object>> results = resultPage.getRecords().stream()
            .map(item -> item.toDict(false, categoryNameMap.get(item.getCategoryId())))
            .collect(Collectors.toList());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("query", q);
        response.put("results", results);
        response.put("total", resultPage.getTotal());
        response.put("page", page);
        response.put("per_page", perPage);
        response.put("pages", resultPage.getPages());

        Map<String, Object> filtersApplied = new LinkedHashMap<>();
        filtersApplied.put("category_id", categoryId);
        filtersApplied.put("min_rating", minRating);
        Map<String, Object> priceRange = new LinkedHashMap<>();
        priceRange.put("min", priceMin);
        priceRange.put("max", priceMax);
        filtersApplied.put("price_range", priceRange);
        response.put("filters_applied", filtersApplied);

        Map<String, Object> sortMap = new LinkedHashMap<>();
        sortMap.put("field", sort);
        sortMap.put("order", order);
        response.put("sort", sortMap);

        return response;
    }

    public Map<String, Object> hotItems(int limit) {
        int safeLimit = Math.min(limit <= 0 ? 10 : limit, 50);
        List<Item> items = itemMapper.selectList(new LambdaQueryWrapper<Item>()
            .eq(Item::getStatus, 1)
            .orderByDesc(Item::getHotScore)
            .last("LIMIT " + safeLimit));
        Map<Integer, String> categoryNameMap = commonLookupService.categoryNameMap(
            items.stream().map(Item::getCategoryId).collect(Collectors.toSet())
        );

        List<Map<String, Object>> data = items.stream()
            .map(item -> item.toDict(false, categoryNameMap.get(item.getCategoryId())))
            .collect(Collectors.toList());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("items", data);
        return response;
    }

    public Map<String, Object> categoryList() {
        List<Category> categories = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
            .eq(Category::getStatus, 1)
            .orderByAsc(Category::getSortOrder));

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("categories", categories.stream().map(Category::toDict).collect(Collectors.toList()));
        return response;
    }

    public Map<String, Object> categoryItems(int categoryId, int page, int perPage) {
        Category category = categoryMapper.selectById(categoryId);
        if (category == null || category.getStatus() == null || category.getStatus() == 0) {
            throw new ApiException(404, "分类不存在");
        }

        Page<Item> p = new Page<>(page, perPage);
        Page<Item> resultPage = itemMapper.selectPage(p, new LambdaQueryWrapper<Item>()
            .eq(Item::getCategoryId, categoryId)
            .eq(Item::getStatus, 1)
            .orderByDesc(Item::getCreatedAt));

        List<Map<String, Object>> items = resultPage.getRecords().stream()
            .map(item -> item.toDict(false, category.getName()))
            .collect(Collectors.toList());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("category", category.toDict());
        response.put("items", items);
        response.put("total", resultPage.getTotal());
        response.put("page", page);
        response.put("per_page", perPage);
        response.put("pages", resultPage.getPages());
        return response;
    }

    public Map<String, Object> bannerList() {
        List<Banner> banners = bannerMapper.selectList(new LambdaQueryWrapper<Banner>()
            .eq(Banner::getStatus, 1)
            .orderByAsc(Banner::getSortOrder));

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("banners", banners.stream().map(Banner::toDict).collect(Collectors.toList()));
        return response;
    }

    private Map<String, Object> message(String text) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", text);
        return result;
    }

    private void applyItemSort(LambdaQueryWrapper<Item> wrapper, String sort, String order, boolean withCreatedTieBreak) {
        boolean desc = "desc".equals(order);
        switch (sort) {
            case "hot" -> wrapper.orderBy(true, !desc, Item::getHotScore);
            case "rating" -> wrapper.orderBy(true, !desc, Item::getAvgRating);
            case "price" -> wrapper.orderBy(true, !desc, Item::getPrice);
            case "view_count" -> wrapper.orderBy(true, !desc, Item::getViewCount);
            case "like_count" -> wrapper.orderBy(true, !desc, Item::getLikeCount);
            case "comment_count" -> wrapper.orderBy(true, !desc, Item::getCommentCount);
            case "collect_count" -> wrapper.orderBy(true, !desc, Item::getCollectCount);
            default -> wrapper.orderBy(true, !desc, Item::getCreatedAt);
        }
        if (withCreatedTieBreak && !"created".equals(sort)) {
            wrapper.orderByDesc(Item::getCreatedAt);
        }
    }

    private void applySearchSort(LambdaQueryWrapper<Item> wrapper, String sort, String order) {
        boolean desc = "desc".equals(order);
        switch (sort) {
            case "hot" -> wrapper.orderBy(true, !desc, Item::getHotScore);
            case "rating" -> wrapper.orderBy(true, !desc, Item::getAvgRating);
            case "price" -> wrapper.orderBy(true, !desc, Item::getPrice);
            case "created" -> wrapper.orderBy(true, !desc, Item::getCreatedAt);
            default -> wrapper.orderByDesc(Item::getCreatedAt);
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static int parseInt(String value, int defaultValue) {
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignore) {
            return defaultValue;
        }
    }

    private static Integer parseNullableInt(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignore) {
            return null;
        }
    }

    private static Double parseNullableDouble(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException ignore) {
            return null;
        }
    }
}
