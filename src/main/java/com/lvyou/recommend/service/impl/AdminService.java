package com.lvyou.recommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lvyou.recommend.common.exception.ApiException;
import com.lvyou.recommend.common.util.DateUtils;
import com.lvyou.recommend.common.util.FilenameUtils;
import com.lvyou.recommend.common.util.PathUtils;
import com.lvyou.recommend.config.AppProperties;
import com.lvyou.recommend.dto.AdminBannerRequest;
import com.lvyou.recommend.dto.AdminCategoryRequest;
import com.lvyou.recommend.dto.AdminItemRequest;
import com.lvyou.recommend.dto.AdminSystemConfigRequest;
import com.lvyou.recommend.dto.AdminUserInputRequest;
import com.lvyou.recommend.entity.Banner;
import com.lvyou.recommend.entity.Category;
import com.lvyou.recommend.entity.Comment;
import com.lvyou.recommend.entity.ForumPost;
import com.lvyou.recommend.entity.ForumReply;
import com.lvyou.recommend.entity.Item;
import com.lvyou.recommend.entity.SystemConfig;
import com.lvyou.recommend.entity.User;
import com.lvyou.recommend.entity.UserBehavior;
import com.lvyou.recommend.mapper.BannerMapper;
import com.lvyou.recommend.mapper.CategoryMapper;
import com.lvyou.recommend.mapper.CommentMapper;
import com.lvyou.recommend.mapper.ForumPostMapper;
import com.lvyou.recommend.mapper.ForumReplyMapper;
import com.lvyou.recommend.mapper.ItemMapper;
import com.lvyou.recommend.mapper.SystemConfigMapper;
import com.lvyou.recommend.mapper.UserBehaviorMapper;
import com.lvyou.recommend.mapper.UserMapper;
import com.lvyou.recommend.security.PasswordHashUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final UserMapper userMapper;
    private final CategoryMapper categoryMapper;
    private final ItemMapper itemMapper;
    private final CommentMapper commentMapper;
    private final ForumPostMapper forumPostMapper;
    private final ForumReplyMapper forumReplyMapper;
    private final BannerMapper bannerMapper;
    private final SystemConfigMapper systemConfigMapper;
    private final UserBehaviorMapper userBehaviorMapper;
    private final CommonLookupService commonLookupService;
    private final AppProperties appProperties;

    public AdminService(UserMapper userMapper,
                        CategoryMapper categoryMapper,
                        ItemMapper itemMapper,
                        CommentMapper commentMapper,
                        ForumPostMapper forumPostMapper,
                        ForumReplyMapper forumReplyMapper,
                        BannerMapper bannerMapper,
                        SystemConfigMapper systemConfigMapper,
                        UserBehaviorMapper userBehaviorMapper,
                        CommonLookupService commonLookupService,
                        AppProperties appProperties) {
        this.userMapper = userMapper;
        this.categoryMapper = categoryMapper;
        this.itemMapper = itemMapper;
        this.commentMapper = commentMapper;
        this.forumPostMapper = forumPostMapper;
        this.forumReplyMapper = forumReplyMapper;
        this.bannerMapper = bannerMapper;
        this.systemConfigMapper = systemConfigMapper;
        this.userBehaviorMapper = userBehaviorMapper;
        this.commonLookupService = commonLookupService;
        this.appProperties = appProperties;
    }

    public Map<String, Object> statistics() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime todayStart = now.toLocalDate().atStartOfDay();
        LocalDateTime weekStart = todayStart.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDateTime monthStart = now.withDayOfMonth(1).toLocalDate().atStartOfDay();

        long totalUsers = userMapper.selectCount(new LambdaQueryWrapper<>());
        long newUsersToday = userMapper.selectCount(new LambdaQueryWrapper<User>().ge(User::getCreatedAt, todayStart));
        long newUsersWeek = userMapper.selectCount(new LambdaQueryWrapper<User>().ge(User::getCreatedAt, weekStart));
        long newUsersMonth = userMapper.selectCount(new LambdaQueryWrapper<User>().ge(User::getCreatedAt, monthStart));

        long totalItems = itemMapper.selectCount(new LambdaQueryWrapper<>());
        long totalCategories = categoryMapper.selectCount(new LambdaQueryWrapper<>());
        long totalComments = commentMapper.selectCount(new LambdaQueryWrapper<>());
        long totalForumPosts = forumPostMapper.selectCount(new LambdaQueryWrapper<>());
        long totalBehaviors = userBehaviorMapper.selectCount(new LambdaQueryWrapper<>());

        List<UserBehavior> todayBehaviors = userBehaviorMapper.selectList(new LambdaQueryWrapper<UserBehavior>().ge(UserBehavior::getCreatedAt, todayStart));
        long activeUsersToday = todayBehaviors.stream().map(UserBehavior::getUserId).filter(id -> id != null).distinct().count();

        List<Item> popularItemRows = itemMapper.selectList(new LambdaQueryWrapper<Item>().orderByDesc(Item::getViewCount).last("LIMIT 10"));
        Map<Integer, String> categoryNames = commonLookupService.categoryNameMap(
            popularItemRows.stream().map(Item::getCategoryId).collect(Collectors.toSet())
        );
        List<Map<String, Object>> popularItems = new ArrayList<>();
        for (Item item : popularItemRows) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", item.getId());
            row.put("name", item.getName());
            row.put("view_count", item.getViewCount() == null ? 0 : item.getViewCount());
            row.put("like_count", item.getLikeCount() == null ? 0 : item.getLikeCount());
            row.put("collect_count", item.getCollectCount() == null ? 0 : item.getCollectCount());
            row.put("comment_count", item.getCommentCount() == null ? 0 : item.getCommentCount());
            row.put("rating_avg", item.getAvgRating() == null ? 0D : item.getAvgRating().doubleValue());
            row.put("category_name", categoryNames.get(item.getCategoryId()));
            popularItems.add(row);
        }

        List<Category> allCategories = categoryMapper.selectList(new LambdaQueryWrapper<>());
        List<Item> allItems = itemMapper.selectList(new LambdaQueryWrapper<>());

        Map<Integer, Long> itemCountByCategory = allItems.stream()
            .collect(Collectors.groupingBy(Item::getCategoryId, Collectors.counting()));

        List<Map<String, Object>> popularCategories = allCategories.stream()
            .map(cat -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", cat.getId());
                row.put("name", cat.getName());
                row.put("item_count", itemCountByCategory.getOrDefault(cat.getId(), 0L));
                return row;
            })
            .sorted((a, b) -> Long.compare((Long) b.get("item_count"), (Long) a.get("item_count")))
            .limit(10)
            .collect(Collectors.toList());

        List<Map<String, Object>> categoryDistribution = allCategories.stream()
            .map(cat -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", cat.getId());
                row.put("name", cat.getName());
                row.put("item_count", itemCountByCategory.getOrDefault(cat.getId(), 0L).intValue());
                return row;
            })
            .sorted((a, b) -> Integer.compare((Integer) b.get("item_count"), (Integer) a.get("item_count")))
            .collect(Collectors.toList());

        LocalDate weekStartDate = todayStart.toLocalDate().minusDays(6);
        List<UserBehavior> weekBehaviors = userBehaviorMapper.selectList(new LambdaQueryWrapper<UserBehavior>()
            .ge(UserBehavior::getCreatedAt, weekStartDate.atStartOfDay())
            .in(UserBehavior::getBehaviorType, List.of("view", "collect")));

        Map<LocalDate, int[]> trendMap = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            LocalDate date = weekStartDate.plusDays(i);
            trendMap.put(date, new int[]{0, 0});
        }
        for (UserBehavior behavior : weekBehaviors) {
            if (behavior.getCreatedAt() == null) {
                continue;
            }
            LocalDate date = behavior.getCreatedAt().toLocalDate();
            int[] values = trendMap.computeIfAbsent(date, key -> new int[]{0, 0});
            if ("view".equals(behavior.getBehaviorType())) {
                values[0] += 1;
            } else if ("collect".equals(behavior.getBehaviorType())) {
                values[1] += 1;
            }
        }

        Map<String, Object> weeklyTrend = new LinkedHashMap<>();
        weeklyTrend.put("dates", trendMap.keySet().stream().map(LocalDate::toString).collect(Collectors.toList()));
        weeklyTrend.put("views", trendMap.values().stream().map(v -> v[0]).collect(Collectors.toList()));
        weeklyTrend.put("collects", trendMap.values().stream().map(v -> v[1]).collect(Collectors.toList()));

        List<String> months = new ArrayList<>();
        List<Long> monthNewItems = new ArrayList<>();
        List<Long> monthNewComments = new ArrayList<>();

        YearMonth current = YearMonth.from(now);
        for (int offset = 5; offset >= 0; offset--) {
            YearMonth month = current.minusMonths(offset);
            LocalDateTime start = month.atDay(1).atStartOfDay();
            LocalDateTime end = month.plusMonths(1).atDay(1).atStartOfDay();

            long countItems = itemMapper.selectCount(new LambdaQueryWrapper<Item>()
                .ge(Item::getCreatedAt, start)
                .lt(Item::getCreatedAt, end));
            long countComments = commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                .ge(Comment::getCreatedAt, start)
                .lt(Comment::getCreatedAt, end));

            months.add(month.toString());
            monthNewItems.add(countItems);
            monthNewComments.add(countComments);
        }

        Map<String, Object> monthlyTrend = new LinkedHashMap<>();
        monthlyTrend.put("months", months);
        monthlyTrend.put("new_items", monthNewItems);
        monthlyTrend.put("new_comments", monthNewComments);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("total_users", totalUsers);
        response.put("new_users_today", newUsersToday);
        response.put("new_users_week", newUsersWeek);
        response.put("new_users_month", newUsersMonth);
        response.put("total_items", totalItems);
        response.put("total_categories", totalCategories);
        response.put("total_comments", totalComments);
        response.put("total_forum_posts", totalForumPosts);
        response.put("total_behaviors", totalBehaviors);
        response.put("active_users_today", activeUsersToday);
        response.put("popular_items", popularItems);
        response.put("popular_categories", popularCategories);
        response.put("server_time", now.toString());
        response.put("weekly_trend", weeklyTrend);
        response.put("category_distribution", categoryDistribution);
        response.put("monthly_trend", monthlyTrend);
        return response;
    }

    public Map<String, Object> userList(int page, int perPage, String search) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(search)) {
            wrapper.and(w -> w.like(User::getUsername, search)
                .or().like(User::getEmail, search)
                .or().like(User::getNickname, search));
        }

        Page<User> resultPage = userMapper.selectPage(new Page<>(page, perPage), wrapper);
        List<Map<String, Object>> items = resultPage.getRecords().stream()
            .map(u -> u.toDict(true, appProperties.getAvatarDefault()))
            .collect(Collectors.toList());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("items", items);
        response.put("total", resultPage.getTotal());
        response.put("page", resultPage.getCurrent());
        response.put("per_page", resultPage.getSize());
        return response;
    }

    @Transactional
    public Map<String, Object> createUser(AdminUserInputRequest request) {
        if (userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, request.getUsername())) > 0) {
            throw new ApiException(400, "用户名已存在");
        }
        if (userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getEmail, request.getEmail())) > 0) {
            throw new ApiException(400, "邮箱已存在");
        }

        LocalDateTime now = LocalDateTime.now();
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setNickname(request.getNickname());
        user.setRole(StringUtils.hasText(request.getRole()) ? request.getRole() : "user");
        user.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        user.setGender(request.getGender() == null ? 0 : request.getGender());
        user.setAvatar(request.getAvatar());
        user.setSignature(request.getSignature());
        user.setBirthday(DateUtils.parseDate(request.getBirthday()));
        user.setCreatedAt(now);
        user.setUpdatedAt(now);

        if (StringUtils.hasText(request.getPassword())) {
            user.setPassword(PasswordHashUtils.generatePasswordHash(request.getPassword()));
        } else {
            user.setPassword(PasswordHashUtils.generatePasswordHash("123456"));
        }

        userMapper.insert(user);
        return user.toDict(true, appProperties.getAvatarDefault());
    }

    public Map<String, Object> userDetail(int userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new ApiException(404, "Resource not found");
        }
        return user.toDict(true, appProperties.getAvatarDefault());
    }

    @Transactional
    public Map<String, Object> updateUser(int userId, AdminUserInputRequest request) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new ApiException(404, "Resource not found");
        }

        if (StringUtils.hasText(request.getEmail()) && !request.getEmail().equals(user.getEmail())) {
            long count = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getEmail, request.getEmail()));
            if (count > 0) {
                throw new ApiException(400, "邮箱已被使用");
            }
            user.setEmail(request.getEmail());
        }

        if (StringUtils.hasText(request.getPhone())) {
            user.setPhone(request.getPhone());
        }
        if (StringUtils.hasText(request.getNickname())) {
            user.setNickname(request.getNickname());
        }
        if (StringUtils.hasText(request.getAvatar())) {
            user.setAvatar(request.getAvatar());
        }
        if (request.getGender() != null) {
            user.setGender(request.getGender());
        }
        if (StringUtils.hasText(request.getBirthday())) {
            user.setBirthday(DateUtils.parseDate(request.getBirthday()));
        }
        if (StringUtils.hasText(request.getSignature())) {
            user.setSignature(request.getSignature());
        }
        if (request.getRole() != null) {
            user.setRole(request.getRole());
        }
        if (request.getStatus() != null) {
            user.setStatus(request.getStatus());
        }
        if (StringUtils.hasText(request.getPassword())) {
            user.setPassword(PasswordHashUtils.generatePasswordHash(request.getPassword()));
        }

        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        return user.toDict(true, appProperties.getAvatarDefault());
    }

    @Transactional
    public Map<String, Object> deleteUser(int userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new ApiException(404, "Resource not found");
        }
        userMapper.deleteById(userId);
        return message("用户删除成功");
    }

    public Map<String, Object> categoryList(int page, int perPage, String search) {
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(search)) {
            wrapper.like(Category::getName, search);
        }
        wrapper.orderByAsc(Category::getSortOrder);

        Page<Category> resultPage = categoryMapper.selectPage(new Page<>(page, perPage), wrapper);
        List<Map<String, Object>> items = resultPage.getRecords().stream().map(Category::toDict).collect(Collectors.toList());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("items", items);
        response.put("total", resultPage.getTotal());
        response.put("page", resultPage.getCurrent());
        response.put("per_page", resultPage.getSize());
        return response;
    }

    @Transactional
    public Map<String, Object> createCategory(AdminCategoryRequest request) {
        String name = trim(request.getName());
        if (!StringUtils.hasText(name)) {
            throw new ApiException(400, "分类名称不能为空");
        }
        if (categoryMapper.selectCount(new LambdaQueryWrapper<Category>().eq(Category::getName, name)) > 0) {
            throw new ApiException(400, "分类名称已存在");
        }

        LocalDateTime now = LocalDateTime.now();
        Category category = new Category();
        category.setName(name);
        category.setDescription(request.getDescription());
        category.setIcon(request.getIcon());
        category.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
        category.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        category.setCreatedAt(now);
        category.setUpdatedAt(now);

        categoryMapper.insert(category);
        return category.toDict();
    }

    public Map<String, Object> categoryDetail(int categoryId) {
        Category category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new ApiException(404, "Resource not found");
        }
        return category.toDict();
    }

    @Transactional
    public Map<String, Object> updateCategory(int categoryId, AdminCategoryRequest request) {
        Category category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new ApiException(404, "Resource not found");
        }

        if (request.getName() != null) {
            String name = trim(request.getName());
            if (!StringUtils.hasText(name)) {
                throw new ApiException(400, "分类名称不能为空");
            }
            long exists = categoryMapper.selectCount(new LambdaQueryWrapper<Category>()
                .eq(Category::getName, name)
                .ne(Category::getId, categoryId));
            if (exists > 0) {
                throw new ApiException(400, "分类名称已存在");
            }
            category.setName(name);
        }

        if (request.getDescription() != null) {
            category.setDescription(request.getDescription());
        }
        if (request.getIcon() != null) {
            category.setIcon(request.getIcon());
        }
        if (request.getSortOrder() != null) {
            category.setSortOrder(request.getSortOrder());
        }
        if (request.getStatus() != null) {
            category.setStatus(request.getStatus());
        }

        category.setUpdatedAt(LocalDateTime.now());
        categoryMapper.updateById(category);
        return category.toDict();
    }

    @Transactional
    public Map<String, Object> deleteCategory(int categoryId) {
        Category category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new ApiException(404, "Resource not found");
        }

        if (itemMapper.selectCount(new LambdaQueryWrapper<Item>().eq(Item::getCategoryId, categoryId)) > 0) {
            throw new ApiException(400, "该分类下还有物品，无法删除");
        }

        categoryMapper.deleteById(categoryId);
        return message("分类删除成功");
    }

    public Map<String, Object> itemList(int page, int perPage, String search) {
        LambdaQueryWrapper<Item> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(search)) {
            wrapper.and(w -> w.like(Item::getName, search)
                .or().like(Item::getSummary, search)
                .or().like(Item::getDetail, search));
        }
        wrapper.orderByDesc(Item::getCreatedAt);

        Page<Item> resultPage = itemMapper.selectPage(new Page<>(page, perPage), wrapper);
        Map<Integer, String> categoryNameMap = commonLookupService.categoryNameMap(
            resultPage.getRecords().stream().map(Item::getCategoryId).collect(Collectors.toSet())
        );

        List<Map<String, Object>> items = resultPage.getRecords().stream()
            .map(item -> item.toDict(true, categoryNameMap.get(item.getCategoryId())))
            .collect(Collectors.toList());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("items", items);
        response.put("total", resultPage.getTotal());
        response.put("page", resultPage.getCurrent());
        response.put("per_page", resultPage.getSize());
        return response;
    }

    @Transactional
    public Map<String, Object> createItem(AdminItemRequest request) {
        LocalDateTime now = LocalDateTime.now();
        Item item = new Item();
        item.setName(request.getName());
        item.setCategoryId(request.getCategoryId());
        item.setSummary(request.getSummary());
        item.setDetail(request.getDetail());
        item.setCoverImage(request.getCoverImage());
        item.setFilePath(request.getFilePath());
        item.setPrice(request.getPrice() == null ? BigDecimal.ZERO : request.getPrice());
        item.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        item.setViewCount(0);
        item.setLikeCount(0);
        item.setCollectCount(0);
        item.setCommentCount(0);
        item.setAvgRating(BigDecimal.ZERO);
        item.setHotScore(BigDecimal.ZERO);
        item.setCreatedAt(now);
        item.setUpdatedAt(now);

        itemMapper.insert(item);
        return item.toDict(true, commonLookupService.categoryName(item.getCategoryId()));
    }

    public Map<String, Object> itemDetail(int itemId) {
        Item item = itemMapper.selectById(itemId);
        if (item == null) {
            throw new ApiException(404, "Resource not found");
        }
        return item.toDict(true, commonLookupService.categoryName(item.getCategoryId()));
    }

    @Transactional
    public Map<String, Object> updateItem(int itemId, AdminItemRequest request) {
        Item item = itemMapper.selectById(itemId);
        if (item == null) {
            throw new ApiException(404, "Resource not found");
        }

        if (StringUtils.hasText(request.getName())) {
            item.setName(request.getName());
        }
        if (request.getCategoryId() != null) {
            item.setCategoryId(request.getCategoryId());
        }
        if (StringUtils.hasText(request.getSummary())) {
            item.setSummary(request.getSummary());
        }
        if (StringUtils.hasText(request.getDetail())) {
            item.setDetail(request.getDetail());
        }
        if (StringUtils.hasText(request.getCoverImage())) {
            item.setCoverImage(request.getCoverImage());
        }
        if (StringUtils.hasText(request.getFilePath())) {
            item.setFilePath(request.getFilePath());
        }
        if (request.getPrice() != null) {
            item.setPrice(request.getPrice());
        }
        if (request.getStatus() != null) {
            item.setStatus(request.getStatus());
        }

        item.setUpdatedAt(LocalDateTime.now());
        itemMapper.updateById(item);
        return item.toDict(true, commonLookupService.categoryName(item.getCategoryId()));
    }

    @Transactional
    public Map<String, Object> deleteItem(int itemId) {
        Item item = itemMapper.selectById(itemId);
        if (item == null) {
            throw new ApiException(404, "Resource not found");
        }
        itemMapper.deleteById(itemId);
        return message("物品删除成功");
    }

    public Map<String, Object> commentList(int page, int perPage, String search, Integer status) {
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();

        if (status != null) {
            wrapper.eq(Comment::getStatus, status);
        }

        List<Integer> userFiltered = new ArrayList<>();
        if (StringUtils.hasText(search)) {
            List<User> matchedUsers = userMapper.selectList(new LambdaQueryWrapper<User>()
                .like(User::getUsername, search)
                .or().like(User::getNickname, search));
            userFiltered = matchedUsers.stream().map(User::getId).collect(Collectors.toList());
            if (userFiltered.isEmpty()) {
                wrapper.like(Comment::getContent, search);
            } else {
                List<Integer> finalUserFiltered = userFiltered;
                wrapper.and(w -> w.like(Comment::getContent, search).or().in(Comment::getUserId, finalUserFiltered));
            }
        }

        wrapper.orderByDesc(Comment::getCreatedAt);
        Page<Comment> resultPage = commentMapper.selectPage(new Page<>(page, perPage), wrapper);

        Set<Integer> userIds = resultPage.getRecords().stream().map(Comment::getUserId).collect(Collectors.toSet());
        Set<Integer> itemIds = resultPage.getRecords().stream().map(Comment::getItemId).collect(Collectors.toSet());
        Map<Integer, Map<String, Object>> userMap = commonLookupService.userDictMap(userIds, false);
        Map<Integer, Item> itemMap = commonLookupService.itemMap(itemIds);

        List<Map<String, Object>> items = new ArrayList<>();
        for (Comment comment : resultPage.getRecords()) {
            Map<String, Object> dict = comment.toDict(userMap.get(comment.getUserId()), null);
            Item item = itemMap.get(comment.getItemId());
            if (item != null) {
                Map<String, Object> itemData = new LinkedHashMap<>();
                itemData.put("id", item.getId());
                itemData.put("name", item.getName());
                itemData.put("cover_image", item.getCoverImage());
                dict.put("item", itemData);
            }
            items.add(dict);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("items", items);
        response.put("total", resultPage.getTotal());
        response.put("page", resultPage.getCurrent());
        response.put("per_page", resultPage.getSize());
        return response;
    }

    public Map<String, Object> commentDetail(int commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new ApiException(404, "Resource not found");
        }
        return comment.toDict(commonLookupService.userDict(comment.getUserId(), false), null);
    }

    @Transactional
    public Map<String, Object> updateComment(int commentId, Integer status) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new ApiException(404, "Resource not found");
        }
        if (status != null) {
            comment.setStatus(status);
            comment.setUpdatedAt(LocalDateTime.now());
            commentMapper.updateById(comment);
        }
        return comment.toDict(commonLookupService.userDict(comment.getUserId(), false), null);
    }

    @Transactional
    public Map<String, Object> deleteComment(int commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new ApiException(404, "Resource not found");
        }
        commentMapper.deleteById(commentId);
        return message("评论删除成功");
    }

    public Map<String, Object> forumPostList(int page, int perPage, String search, Integer status) {
        LambdaQueryWrapper<ForumPost> wrapper = new LambdaQueryWrapper<>();

        if (status != null) {
            wrapper.eq(ForumPost::getStatus, status);
        }

        if (StringUtils.hasText(search)) {
            List<User> matchedUsers = userMapper.selectList(new LambdaQueryWrapper<User>()
                .like(User::getUsername, search)
                .or().like(User::getNickname, search));
            List<Integer> userIds = matchedUsers.stream().map(User::getId).collect(Collectors.toList());
            if (userIds.isEmpty()) {
                wrapper.and(w -> w.like(ForumPost::getTitle, search).or().like(ForumPost::getContent, search));
            } else {
                wrapper.and(w -> w.like(ForumPost::getTitle, search)
                    .or().like(ForumPost::getContent, search)
                    .or().in(ForumPost::getUserId, userIds));
            }
        }

        wrapper.orderByDesc(ForumPost::getCreatedAt);

        Page<ForumPost> resultPage = forumPostMapper.selectPage(new Page<>(page, perPage), wrapper);

        Set<Integer> userIds = resultPage.getRecords().stream().map(ForumPost::getUserId).collect(Collectors.toSet());
        Map<Integer, Map<String, Object>> userMap = commonLookupService.userDictMap(userIds, false);

        List<Map<String, Object>> posts = resultPage.getRecords().stream()
            .map(post -> post.toDict(true, userMap.get(post.getUserId())))
            .collect(Collectors.toList());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("posts", posts);
        response.put("total", resultPage.getTotal());
        response.put("page", resultPage.getCurrent());
        response.put("per_page", resultPage.getSize());
        return response;
    }

    public Map<String, Object> forumPostDetail(int postId) {
        ForumPost post = forumPostMapper.selectById(postId);
        if (post == null) {
            throw new ApiException(404, "Resource not found");
        }
        return post.toDict(true, commonLookupService.userDict(post.getUserId(), false));
    }

    public Map<String, Object> forumPostReplies(int postId, int page, int perPage) {
        ForumPost post = forumPostMapper.selectById(postId);
        if (post == null) {
            throw new ApiException(404, "Resource not found");
        }

        Page<ForumReply> resultPage = forumReplyMapper.selectPage(new Page<>(page, perPage),
            new LambdaQueryWrapper<ForumReply>()
                .eq(ForumReply::getPostId, postId)
                .orderByAsc(ForumReply::getCreatedAt));

        List<ForumReply> replies = resultPage.getRecords();
        Set<Integer> userIds = replies.stream()
            .map(ForumReply::getUserId)
            .filter(id -> id != null)
            .collect(Collectors.toSet());

        Set<Integer> replyToIds = replies.stream()
            .map(ForumReply::getReplyToId)
            .filter(id -> id != null)
            .collect(Collectors.toSet());

        Map<Integer, ForumReply> replyToMap = replyToIds.isEmpty()
            ? Map.of()
            : forumReplyMapper.selectList(new LambdaQueryWrapper<ForumReply>().in(ForumReply::getId, replyToIds))
                .stream()
                .collect(Collectors.toMap(ForumReply::getId, r -> r, (a, b) -> a));

        replyToMap.values().forEach(reply -> userIds.add(reply.getUserId()));
        Map<Integer, Map<String, Object>> userMap = commonLookupService.userDictMap(userIds, false);

        List<Map<String, Object>> replyItems = new ArrayList<>();
        for (ForumReply reply : replies) {
            Map<String, Object> replyToUser = null;
            if (reply.getReplyToId() != null) {
                ForumReply targetReply = replyToMap.get(reply.getReplyToId());
                if (targetReply != null) {
                    replyToUser = userMap.get(targetReply.getUserId());
                }
            }
            replyItems.add(reply.toDict(userMap.get(reply.getUserId()), replyToUser));
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("replies", replyItems);
        response.put("total", resultPage.getTotal());
        response.put("page", resultPage.getCurrent());
        response.put("per_page", resultPage.getSize());
        response.put("pages", resultPage.getPages());
        return response;
    }

    @Transactional
    public Map<String, Object> updateForumPost(int postId, Map<String, Object> payload) {
        ForumPost post = forumPostMapper.selectById(postId);
        if (post == null) {
            throw new ApiException(404, "Resource not found");
        }
        if (payload.containsKey("status")) {
            Object status = payload.get("status");
            if (status instanceof Number number) {
                post.setStatus(number.intValue());
            }
        }
        post.setUpdatedAt(LocalDateTime.now());
        forumPostMapper.updateById(post);
        return post.toDict(true, commonLookupService.userDict(post.getUserId(), false));
    }

    @Transactional
    public Map<String, Object> deleteForumPost(int postId) {
        ForumPost post = forumPostMapper.selectById(postId);
        if (post == null) {
            throw new ApiException(404, "Resource not found");
        }
        forumPostMapper.deleteById(postId);
        return message("帖子删除成功");
    }

    public Map<String, Object> bannerList(int page, int perPage, String search, Integer status) {
        LambdaQueryWrapper<Banner> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(search)) {
            wrapper.and(w -> w.like(Banner::getTitle, search).or().like(Banner::getLinkUrl, search));
        }
        if (status != null) {
            wrapper.eq(Banner::getStatus, status);
        }
        wrapper.orderByAsc(Banner::getSortOrder);

        Page<Banner> resultPage = bannerMapper.selectPage(new Page<>(page, perPage), wrapper);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("items", resultPage.getRecords().stream().map(Banner::toDict).collect(Collectors.toList()));
        response.put("total", resultPage.getTotal());
        response.put("page", resultPage.getCurrent());
        response.put("per_page", resultPage.getSize());
        return response;
    }

    @Transactional
    public Map<String, Object> createBanner(AdminBannerRequest request) {
        LocalDateTime now = LocalDateTime.now();
        Banner banner = new Banner();
        banner.setTitle(request.getTitle());
        banner.setImagePath(request.getImagePath());
        banner.setLinkUrl(request.getLinkUrl());
        banner.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
        banner.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        banner.setCreatedAt(now);
        banner.setUpdatedAt(now);
        bannerMapper.insert(banner);
        return banner.toDict();
    }

    public Map<String, Object> bannerDetail(int bannerId) {
        Banner banner = bannerMapper.selectById(bannerId);
        if (banner == null) {
            throw new ApiException(404, "Resource not found");
        }
        return banner.toDict();
    }

    @Transactional
    public Map<String, Object> updateBanner(int bannerId, AdminBannerRequest request) {
        Banner banner = bannerMapper.selectById(bannerId);
        if (banner == null) {
            throw new ApiException(404, "Resource not found");
        }

        if (StringUtils.hasText(request.getTitle())) {
            banner.setTitle(request.getTitle());
        }
        if (StringUtils.hasText(request.getImagePath())) {
            banner.setImagePath(request.getImagePath());
        }
        if (StringUtils.hasText(request.getLinkUrl())) {
            banner.setLinkUrl(request.getLinkUrl());
        }
        if (request.getSortOrder() != null) {
            banner.setSortOrder(request.getSortOrder());
        }
        if (request.getStatus() != null) {
            banner.setStatus(request.getStatus());
        }
        banner.setUpdatedAt(LocalDateTime.now());
        bannerMapper.updateById(banner);
        return banner.toDict();
    }

    @Transactional
    public Map<String, Object> deleteBanner(int bannerId) {
        Banner banner = bannerMapper.selectById(bannerId);
        if (banner == null) {
            throw new ApiException(404, "Resource not found");
        }
        bannerMapper.deleteById(bannerId);
        return message("轮播图删除成功");
    }

    public Map<String, Object> systemConfigList(int page, int perPage, String search, String type) {
        LambdaQueryWrapper<SystemConfig> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(search)) {
            wrapper.and(w -> w.like(SystemConfig::getConfigKey, search).or().like(SystemConfig::getDescription, search));
        }
        if (StringUtils.hasText(type)) {
            wrapper.eq(SystemConfig::getConfigType, type);
        }
        wrapper.orderByDesc(SystemConfig::getId);

        Page<SystemConfig> resultPage = systemConfigMapper.selectPage(new Page<>(page, perPage), wrapper);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("items", resultPage.getRecords().stream().map(SystemConfig::toDict).collect(Collectors.toList()));
        response.put("total", resultPage.getTotal());
        response.put("page", resultPage.getCurrent());
        response.put("per_page", resultPage.getSize());
        return response;
    }

    @Transactional
    public Map<String, Object> createSystemConfig(AdminSystemConfigRequest request) {
        if (systemConfigMapper.selectCount(new LambdaQueryWrapper<SystemConfig>().eq(SystemConfig::getConfigKey, request.getConfigKey())) > 0) {
            throw new ApiException(400, "配置键已存在");
        }

        LocalDateTime now = LocalDateTime.now();
        SystemConfig config = new SystemConfig();
        config.setConfigKey(request.getConfigKey());
        config.setConfigValue(request.getConfigValue());
        config.setConfigType(StringUtils.hasText(request.getConfigType()) ? request.getConfigType() : "string");
        config.setDescription(request.getDescription());
        config.setCreatedAt(now);
        config.setUpdatedAt(now);
        systemConfigMapper.insert(config);
        return config.toDict();
    }

    public Map<String, Object> systemConfigDetail(int configId) {
        SystemConfig config = systemConfigMapper.selectById(configId);
        if (config == null) {
            throw new ApiException(404, "Resource not found");
        }
        return config.toDict();
    }

    @Transactional
    public Map<String, Object> updateSystemConfig(int configId, AdminSystemConfigRequest request) {
        SystemConfig config = systemConfigMapper.selectById(configId);
        if (config == null) {
            throw new ApiException(404, "Resource not found");
        }

        if (StringUtils.hasText(request.getConfigValue())) {
            config.setConfigValue(request.getConfigValue());
        }
        if (StringUtils.hasText(request.getConfigType())) {
            config.setConfigType(request.getConfigType());
        }
        if (StringUtils.hasText(request.getDescription())) {
            config.setDescription(request.getDescription());
        }
        config.setUpdatedAt(LocalDateTime.now());
        systemConfigMapper.updateById(config);
        return config.toDict();
    }

    @Transactional
    public Map<String, Object> deleteSystemConfig(int configId) {
        SystemConfig config = systemConfigMapper.selectById(configId);
        if (config == null) {
            throw new ApiException(404, "Resource not found");
        }
        systemConfigMapper.deleteById(configId);
        return message("配置删除成功");
    }

    public Map<String, Object> upload(MultipartFile file) {
        if (file == null) {
            throw new ApiException(400, "没有文件上传");
        }
        String originalName = file.getOriginalFilename();
        if (!StringUtils.hasText(originalName)) {
            throw new ApiException(400, "文件名不能为空");
        }

        String basename = FilenameUtils.safeBasename(originalName);
        String ext = FilenameUtils.extension(basename);

        Set<String> allowed = Set.of("png", "jpg", "jpeg", "gif", "bmp", "webp", "svg", "ico");
        if (!StringUtils.hasText(ext)) {
            throw new ApiException(400, "文件格式不正确");
        }
        if (!allowed.contains(ext)) {
            throw new ApiException(400, "不支持的文件格式，仅支持：" + String.join(", ", allowed));
        }

        String uniqueFilename = FilenameUtils.generateFilename(basename);
        java.nio.file.Path uploadPath = PathUtils.resolvePath(appProperties.getStaticRoot()).resolve("uploads");

        try {
            java.nio.file.Files.createDirectories(uploadPath);
            file.transferTo(uploadPath.resolve(uniqueFilename));
        } catch (IOException e) {
            throw new ApiException(500, "上传失败: " + e.getMessage());
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "文件上传成功");
        response.put("filename", uniqueFilename);
        response.put("url", "/static/uploads/" + uniqueFilename);
        return response;
    }

    public Map<String, Object> uploadMultiple(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new ApiException(400, "没有文件上传");
        }

        Set<String> allowed = Set.of("png", "jpg", "jpeg", "gif", "bmp", "webp", "svg", "ico");
        java.nio.file.Path uploadPath = PathUtils.resolvePath(appProperties.getStaticRoot()).resolve("uploads");
        List<Map<String, Object>> uploaded = new ArrayList<>();

        try {
            java.nio.file.Files.createDirectories(uploadPath);
        } catch (IOException e) {
            throw new ApiException(500, "上传失败: " + e.getMessage());
        }

        for (MultipartFile file : files) {
            if (file == null || file.isEmpty() || !StringUtils.hasText(file.getOriginalFilename())) {
                continue;
            }

            String basename = FilenameUtils.safeBasename(file.getOriginalFilename());
            String ext = FilenameUtils.extension(basename);
            if (!StringUtils.hasText(ext) || !allowed.contains(ext)) {
                continue;
            }

            String uniqueFilename = FilenameUtils.generateFilename(basename);
            try {
                file.transferTo(uploadPath.resolve(uniqueFilename));
            } catch (IOException ignore) {
                continue;
            }

            Map<String, Object> fileInfo = new LinkedHashMap<>();
            fileInfo.put("filename", uniqueFilename);
            fileInfo.put("url", "/static/uploads/" + uniqueFilename);
            uploaded.add(fileInfo);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "文件批量上传成功");
        response.put("files", uploaded);
        return response;
    }

    private Map<String, Object> message(String msg) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", msg);
        return response;
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
