package com.lvyou.recommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.lvyou.recommend.common.exception.ApiException;
import com.lvyou.recommend.common.util.DateUtils;
import com.lvyou.recommend.common.util.FilenameUtils;
import com.lvyou.recommend.common.util.PathUtils;
import com.lvyou.recommend.common.util.ValidationUtils;
import com.lvyou.recommend.config.AppProperties;
import com.lvyou.recommend.dto.ChangePasswordRequest;
import com.lvyou.recommend.entity.Comment;
import com.lvyou.recommend.entity.ForumPost;
import com.lvyou.recommend.entity.Item;
import com.lvyou.recommend.entity.User;
import com.lvyou.recommend.entity.UserBehavior;
import com.lvyou.recommend.entity.UserCollection;
import com.lvyou.recommend.entity.UserLike;
import com.lvyou.recommend.mapper.CommentMapper;
import com.lvyou.recommend.mapper.ForumPostMapper;
import com.lvyou.recommend.mapper.ItemMapper;
import com.lvyou.recommend.mapper.UserBehaviorMapper;
import com.lvyou.recommend.mapper.UserCollectionMapper;
import com.lvyou.recommend.mapper.UserLikeMapper;
import com.lvyou.recommend.mapper.UserMapper;
import com.lvyou.recommend.security.PasswordHashUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserMapper userMapper;
    private final UserCollectionMapper userCollectionMapper;
    private final UserBehaviorMapper userBehaviorMapper;
    private final UserLikeMapper userLikeMapper;
    private final CommentMapper commentMapper;
    private final ForumPostMapper forumPostMapper;
    private final ItemMapper itemMapper;
    private final CommonLookupService commonLookupService;
    private final AppProperties appProperties;

    public UserService(UserMapper userMapper,
                       UserCollectionMapper userCollectionMapper,
                       UserBehaviorMapper userBehaviorMapper,
                       UserLikeMapper userLikeMapper,
                       CommentMapper commentMapper,
                       ForumPostMapper forumPostMapper,
                       ItemMapper itemMapper,
                       CommonLookupService commonLookupService,
                       AppProperties appProperties) {
        this.userMapper = userMapper;
        this.userCollectionMapper = userCollectionMapper;
        this.userBehaviorMapper = userBehaviorMapper;
        this.userLikeMapper = userLikeMapper;
        this.commentMapper = commentMapper;
        this.forumPostMapper = forumPostMapper;
        this.itemMapper = itemMapper;
        this.commonLookupService = commonLookupService;
        this.appProperties = appProperties;
    }

    public Map<String, Object> getProfile(User user) {
        User latest = userMapper.selectById(user.getId());
        if (latest == null) {
            throw new ApiException(404, "用户不存在");
        }
        return latest.toDict(true, appProperties.getAvatarDefault());
    }

    public Map<String, Object> updateProfile(User user, JsonNode payload) {
        User latest = userMapper.selectById(user.getId());
        if (latest == null) {
            throw new ApiException(404, "用户不存在");
        }

        if (payload.has("nickname")) {
            String nickname = textValue(payload.get("nickname"));
            latest.setNickname(nickname == null ? "" : nickname.trim());
        }

        if (payload.has("gender") && payload.get("gender").canConvertToInt()) {
            int gender = payload.get("gender").asInt();
            if (gender == 0 || gender == 1 || gender == 2) {
                latest.setGender(gender);
            }
        }

        if (payload.has("birthday")) {
            JsonNode birthdayNode = payload.get("birthday");
            if (birthdayNode == null || birthdayNode.isNull() || !StringUtils.hasText(birthdayNode.asText())) {
                latest.setBirthday(null);
            } else {
                LocalDate birthday = DateUtils.parseDate(birthdayNode.asText());
                if (birthday == null) {
                    throw new ApiException(400, "生日格式错误，应为YYYY-MM-DD");
                }
                latest.setBirthday(birthday);
            }
        }

        if (payload.has("signature")) {
            String signature = textValue(payload.get("signature"));
            if (signature != null && signature.length() > 255) {
                signature = signature.substring(0, 255);
            }
            latest.setSignature(signature == null ? "" : signature.trim());
        }

        if (payload.has("phone")) {
            String phone = textValue(payload.get("phone"));
            phone = phone == null ? "" : phone.trim();
            if (StringUtils.hasText(phone) && !ValidationUtils.validatePhone(phone)) {
                throw new ApiException(400, "手机号格式错误");
            }
            latest.setPhone(phone);
        }

        latest.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(latest);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "更新成功");
        result.put("user", latest.toDict(true, appProperties.getAvatarDefault()));
        return result;
    }

    public Map<String, Object> uploadAvatar(User user, MultipartFile file) {
        User latest = userMapper.selectById(user.getId());
        if (latest == null) {
            throw new ApiException(404, "用户不存在");
        }

        if (file == null || file.isEmpty()) {
            throw new ApiException(400, "请选择要上传的图片");
        }

        String original = file.getOriginalFilename();
        if (!StringUtils.hasText(original)) {
            throw new ApiException(400, "请选择要上传的图片");
        }

        Set<String> allowed = Set.of("jpg", "jpeg", "png", "gif", "webp");
        String ext = FilenameUtils.extension(original);
        if (!allowed.contains(ext)) {
            throw new ApiException(400, "只支持jpg, jpeg, png, gif, webp格式的图片");
        }

        String safeName = FilenameUtils.safeBasename(original);
        String newFilename = "avatar_" + user.getId() + "_" + FilenameUtils.generateFilename(safeName);

        Path uploadPath = PathUtils.resolvePath(appProperties.getStaticRoot()).resolve("uploads").resolve("avatars");
        try {
            Files.createDirectories(uploadPath);
            file.transferTo(uploadPath.resolve(newFilename));
        } catch (IOException e) {
            throw new ApiException(500, "上传失败: " + e.getMessage());
        }

        latest.setAvatar("/static/uploads/avatars/" + newFilename);
        latest.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(latest);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "头像上传成功");
        result.put("avatar", latest.getAvatar());
        return result;
    }

    public Map<String, Object> changePassword(User user, ChangePasswordRequest request) {
        User latest = userMapper.selectById(user.getId());
        if (latest == null) {
            throw new ApiException(404, "用户不存在");
        }

        String oldPassword = request.getOldPassword() == null ? "" : request.getOldPassword();
        String newPassword = request.getNewPassword() == null ? "" : request.getNewPassword();

        if (!StringUtils.hasText(oldPassword) || !StringUtils.hasText(newPassword)) {
            throw new ApiException(400, "原密码和新密码不能为空");
        }

        if (!PasswordHashUtils.checkPasswordHash(latest.getPassword(), oldPassword)) {
            throw new ApiException(400, "原密码错误");
        }

        if (newPassword.length() < 6) {
            throw new ApiException(400, "新密码长度至少6位");
        }

        latest.setPassword(PasswordHashUtils.generatePasswordHash(newPassword));
        latest.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(latest);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "密码修改成功");
        return result;
    }

    public Map<String, Object> getCollections(User user, int page, int perPage) {
        Page<UserCollection> p = new Page<>(page, perPage);
        LambdaQueryWrapper<UserCollection> wrapper = new LambdaQueryWrapper<UserCollection>()
            .eq(UserCollection::getUserId, user.getId())
            .orderByDesc(UserCollection::getCreatedAt);
        Page<UserCollection> resultPage = userCollectionMapper.selectPage(p, wrapper);

        List<UserCollection> collections = resultPage.getRecords();
        Set<Integer> itemIds = collections.stream().map(UserCollection::getItemId).collect(Collectors.toSet());
        Map<Integer, Item> itemMap = commonLookupService.itemMap(itemIds);
        Map<Integer, String> categoryNames = commonLookupService.categoryNameMap(
            itemMap.values().stream().map(Item::getCategoryId).collect(Collectors.toSet())
        );

        List<Map<String, Object>> items = new ArrayList<>();
        for (UserCollection collection : collections) {
            Item item = itemMap.get(collection.getItemId());
            if (item == null) {
                continue;
            }
            Map<String, Object> itemDict = item.toDict(true, categoryNames.get(item.getCategoryId()));
            itemDict.put("collected_at", collection.getCreatedAt() == null ? null : collection.getCreatedAt().toString());
            items.add(itemDict);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("items", items);
        response.put("total", resultPage.getTotal());
        response.put("page", page);
        response.put("per_page", perPage);
        response.put("pages", resultPage.getPages());
        return response;
    }

    public Map<String, Object> getViewHistory(User user, Map<String, String> params) {
        HistoryQuery query = HistoryQuery.from(params, 10);
        List<UserBehavior> behaviors = userBehaviorMapper.selectList(new LambdaQueryWrapper<UserBehavior>()
            .eq(UserBehavior::getUserId, user.getId())
            .eq(UserBehavior::getBehaviorType, "view"));
        return buildHistoryResponse(behaviors, user, query, "view", true);
    }

    public Map<String, Object> getLikeHistory(User user, Map<String, String> params) {
        HistoryQuery query = HistoryQuery.from(params, 10);
        List<UserBehavior> behaviors = userBehaviorMapper.selectList(new LambdaQueryWrapper<UserBehavior>()
            .eq(UserBehavior::getUserId, user.getId())
            .eq(UserBehavior::getBehaviorType, "like"));
        return buildHistoryResponse(behaviors, user, query, "like", true);
    }

    public Map<String, Object> getComments(User user, int page, int perPage) {
        Page<Comment> p = new Page<>(page, perPage);
        Page<Comment> resultPage = commentMapper.selectPage(p, new LambdaQueryWrapper<Comment>()
            .eq(Comment::getUserId, user.getId())
            .orderByDesc(Comment::getCreatedAt));

        List<Comment> comments = resultPage.getRecords();
        Set<Integer> itemIds = comments.stream().map(Comment::getItemId).collect(Collectors.toSet());
        Map<Integer, Item> itemMap = commonLookupService.itemMap(itemIds);
        Map<String, Object> currentUser = user.toDict(false, appProperties.getAvatarDefault());

        List<Map<String, Object>> items = new ArrayList<>();
        for (Comment comment : comments) {
            Map<String, Object> commentDict = comment.toDict(currentUser, null);
            Item item = itemMap.get(comment.getItemId());
            if (item != null) {
                Map<String, Object> itemData = new LinkedHashMap<>();
                itemData.put("id", item.getId());
                itemData.put("name", item.getName());
                itemData.put("cover_image", item.getCoverImage());
                commentDict.put("item", itemData);
            }
            items.add(commentDict);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("items", items);
        response.put("total", resultPage.getTotal());
        response.put("page", page);
        response.put("per_page", perPage);
        response.put("pages", resultPage.getPages());
        return response;
    }

    public Map<String, Object> getPosts(User user, int page, int perPage) {
        Page<ForumPost> p = new Page<>(page, perPage);
        Page<ForumPost> resultPage = forumPostMapper.selectPage(p, new LambdaQueryWrapper<ForumPost>()
            .eq(ForumPost::getUserId, user.getId())
            .orderByDesc(ForumPost::getCreatedAt));

        Map<String, Object> currentUser = user.toDict(false, appProperties.getAvatarDefault());
        List<Map<String, Object>> posts = resultPage.getRecords().stream()
            .map(post -> post.toDict(false, currentUser))
            .collect(Collectors.toList());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("items", posts);
        response.put("total", resultPage.getTotal());
        response.put("page", page);
        response.put("per_page", perPage);
        response.put("pages", resultPage.getPages());
        return response;
    }

    private Map<String, Object> buildHistoryResponse(List<UserBehavior> behaviors,
                                                     User user,
                                                     HistoryQuery query,
                                                     String historyType,
                                                     boolean includeCurrentLikeStatus) {
        if (behaviors == null || behaviors.isEmpty()) {
            return emptyHistoryResponse(query);
        }

        Set<Integer> itemIds = behaviors.stream().map(UserBehavior::getItemId).collect(Collectors.toSet());
        Map<Integer, Item> itemMap = commonLookupService.itemMap(itemIds);

        Map<Integer, HistoryAggregate> grouped = new HashMap<>();
        for (UserBehavior behavior : behaviors) {
            Item item = itemMap.get(behavior.getItemId());
            if (item == null || item.getStatus() == null || item.getStatus() == 0) {
                continue;
            }
            if (!query.matches(item, behavior.getCreatedAt())) {
                continue;
            }

            HistoryAggregate aggregate = grouped.computeIfAbsent(item.getId(), id -> new HistoryAggregate(item));
            aggregate.count += 1;
            if (aggregate.historyTime == null || (behavior.getCreatedAt() != null && behavior.getCreatedAt().isAfter(aggregate.historyTime))) {
                aggregate.historyTime = behavior.getCreatedAt();
            }
        }

        List<HistoryAggregate> aggregates = new ArrayList<>(grouped.values());
        Map<Integer, String> categoryNameMap = commonLookupService.categoryNameMap(
            aggregates.stream().map(a -> a.item.getCategoryId()).collect(Collectors.toSet())
        );

        Comparator<HistoryAggregate> comparator = query.buildComparator(historyType);
        aggregates.sort(comparator);

        int total = aggregates.size();
        int start = Math.min((query.page - 1) * query.perPage, total);
        int end = Math.min(start + query.perPage, total);
        List<HistoryAggregate> pageData = aggregates.subList(start, end);

        Set<Integer> currentLiked = Collections.emptySet();
        if (includeCurrentLikeStatus && "like".equals(historyType) && !pageData.isEmpty()) {
            Set<Integer> pageIds = pageData.stream().map(a -> a.item.getId()).collect(Collectors.toSet());
            List<UserLike> likes = userLikeMapper.selectList(new LambdaQueryWrapper<UserLike>()
                .eq(UserLike::getUserId, user.getId())
                .in(UserLike::getItemId, pageIds));
            currentLiked = likes.stream().map(UserLike::getItemId).collect(Collectors.toSet());
        }

        List<Map<String, Object>> items = new ArrayList<>();
        for (HistoryAggregate aggregate : pageData) {
            Item item = aggregate.item;
            Map<String, Object> itemData = item.toDict(false, categoryNameMap.get(item.getCategoryId()));
            itemData.put("history_type", historyType);
            itemData.put("history_time", aggregate.historyTime == null ? null : aggregate.historyTime.toString());
            if ("view".equals(historyType)) {
                itemData.put("view_times", aggregate.count);
            } else {
                itemData.put("like_times", aggregate.count);
                itemData.put("is_currently_liked", currentLiked.contains(item.getId()));
            }
            items.add(itemData);
        }

        int pages = total == 0 ? 0 : (total + query.perPage - 1) / query.perPage;

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("items", items);
        response.put("total", total);
        response.put("page", query.page);
        response.put("per_page", query.perPage);
        response.put("pages", pages);

        Map<String, Object> filters = new LinkedHashMap<>();
        filters.put("keyword", query.keyword);
        filters.put("category_id", query.categoryId);
        filters.put("date_filter", query.dateFilter);
        filters.put("date_from", query.dateFromRaw);
        filters.put("date_to", query.dateToRaw);
        response.put("filters", filters);

        Map<String, Object> sort = new LinkedHashMap<>();
        sort.put("field", query.sort);
        sort.put("order", query.order);
        response.put("sort", sort);

        return response;
    }

    private Map<String, Object> emptyHistoryResponse(HistoryQuery query) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("items", new ArrayList<>());
        response.put("total", 0);
        response.put("page", query.page);
        response.put("per_page", query.perPage);
        response.put("pages", 0);

        Map<String, Object> filters = new LinkedHashMap<>();
        filters.put("keyword", query.keyword);
        filters.put("category_id", query.categoryId);
        filters.put("date_filter", query.dateFilter);
        filters.put("date_from", query.dateFromRaw);
        filters.put("date_to", query.dateToRaw);
        response.put("filters", filters);

        Map<String, Object> sort = new LinkedHashMap<>();
        sort.put("field", query.sort);
        sort.put("order", query.order);
        response.put("sort", sort);
        return response;
    }

    private String textValue(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        return node.asText();
    }

    private static class HistoryAggregate {
        private final Item item;
        private int count;
        private LocalDateTime historyTime;

        private HistoryAggregate(Item item) {
            this.item = item;
        }
    }

    private static class HistoryQuery {
        private int page;
        private int perPage;
        private String keyword;
        private Integer categoryId;
        private String dateFilter;
        private String dateFromRaw;
        private String dateToRaw;
        private LocalDateTime dateFrom;
        private LocalDateTime dateTo;
        private String sort;
        private String order;

        private static HistoryQuery from(Map<String, String> params, int defaultPerPage) {
            HistoryQuery query = new HistoryQuery();
            query.page = Math.max(1, parseInt(params.get("page"), 1));
            query.perPage = parseInt(params.get("per_page"), defaultPerPage);
            query.perPage = Math.min(Math.max(1, query.perPage), 100);
            query.keyword = trim(params.get("keyword"));
            query.categoryId = parseNullableInt(params.get("category_id"));
            query.dateFilter = trim(params.get("date_filter")).toLowerCase(Locale.ROOT);
            if (!Set.of("today", "week", "month", "year").contains(query.dateFilter)) {
                query.dateFilter = "";
            }
            query.dateFromRaw = trim(params.get("date_from"));
            query.dateToRaw = trim(params.get("date_to"));
            LocalDate dateFrom = DateUtils.parseDate(query.dateFromRaw);
            LocalDate dateTo = DateUtils.parseDate(query.dateToRaw);
            query.dateFrom = DateUtils.startOfDay(dateFrom);
            query.dateTo = DateUtils.nextDayStart(dateTo);
            query.sort = trim(params.getOrDefault("sort", "recent"));
            query.order = trim(params.getOrDefault("order", "desc")).toLowerCase(Locale.ROOT);
            if (!"asc".equals(query.order) && !"desc".equals(query.order)) {
                query.order = "desc";
            }
            return query;
        }

        private boolean matches(Item item, LocalDateTime behaviorTime) {
            if (item == null) {
                return false;
            }
            if (StringUtils.hasText(keyword) && (item.getName() == null || !item.getName().contains(keyword))) {
                return false;
            }
            if (categoryId != null && !Objects.equals(categoryId, item.getCategoryId())) {
                return false;
            }

            LocalDateTime now = LocalDateTime.now();
            if (StringUtils.hasText(dateFilter) && behaviorTime != null) {
                LocalDateTime start;
                switch (dateFilter) {
                    case "today" -> start = now.toLocalDate().atStartOfDay();
                    case "week" -> start = now.minusDays(7);
                    case "month" -> start = now.minusDays(30);
                    default -> start = now.minusDays(365);
                }
                if (behaviorTime.isBefore(start)) {
                    return false;
                }
            }

            if (dateFrom != null && behaviorTime != null && behaviorTime.isBefore(dateFrom)) {
                return false;
            }

            if (dateTo != null && behaviorTime != null && !behaviorTime.isBefore(dateTo)) {
                return false;
            }
            return true;
        }

        private Comparator<HistoryAggregate> buildComparator(String historyType) {
            Comparator<HistoryAggregate> base;
            if ("name".equals(sort)) {
                base = Comparator.comparing(a -> a.item.getName() == null ? "" : a.item.getName(), String::compareToIgnoreCase);
            } else if (("view".equals(historyType) && "view_times".equals(sort))
                || ("like".equals(historyType) && "like_times".equals(sort))) {
                base = Comparator.comparingInt(a -> a.count);
            } else if ("view_count".equals(sort)) {
                base = Comparator.comparingInt(a -> a.item.getViewCount() == null ? 0 : a.item.getViewCount());
            } else if ("like_count".equals(sort)) {
                base = Comparator.comparingInt(a -> a.item.getLikeCount() == null ? 0 : a.item.getLikeCount());
            } else if ("collect_count".equals(sort)) {
                base = Comparator.comparingInt(a -> a.item.getCollectCount() == null ? 0 : a.item.getCollectCount());
            } else if ("hot_score".equals(sort)) {
                base = Comparator.comparingDouble(a -> a.item.getHotScore() == null ? 0D : a.item.getHotScore().doubleValue());
            } else {
                base = Comparator.comparing(a -> a.historyTime == null ? LocalDateTime.MIN : a.historyTime);
            }

            Comparator<HistoryAggregate> tieBreak = Comparator.comparing(a -> a.historyTime == null ? LocalDateTime.MIN : a.historyTime);
            Comparator<HistoryAggregate> comparator = base.thenComparing(tieBreak);
            if ("desc".equals(order)) {
                comparator = comparator.reversed();
            }
            return comparator;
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

        private static String trim(String value) {
            return value == null ? "" : value.trim();
        }
    }
}
