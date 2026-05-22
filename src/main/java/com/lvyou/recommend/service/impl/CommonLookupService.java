package com.lvyou.recommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lvyou.recommend.config.AppProperties;
import com.lvyou.recommend.entity.Category;
import com.lvyou.recommend.entity.Item;
import com.lvyou.recommend.entity.User;
import com.lvyou.recommend.mapper.CategoryMapper;
import com.lvyou.recommend.mapper.ItemMapper;
import com.lvyou.recommend.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CommonLookupService {

    private final UserMapper userMapper;
    private final ItemMapper itemMapper;
    private final CategoryMapper categoryMapper;
    private final AppProperties appProperties;

    public CommonLookupService(UserMapper userMapper, ItemMapper itemMapper, CategoryMapper categoryMapper, AppProperties appProperties) {
        this.userMapper = userMapper;
        this.itemMapper = itemMapper;
        this.categoryMapper = categoryMapper;
        this.appProperties = appProperties;
    }

    public Map<Integer, String> categoryNameMap(Collection<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Category> categories = categoryMapper.selectList(new LambdaQueryWrapper<Category>().in(Category::getId, ids));
        return categories.stream().collect(Collectors.toMap(Category::getId, Category::getName, (a, b) -> a));
    }

    public String categoryName(Integer categoryId) {
        if (categoryId == null) {
            return null;
        }
        Category category = categoryMapper.selectById(categoryId);
        return category == null ? null : category.getName();
    }

    public Map<Integer, Item> itemMap(Collection<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Item> items = itemMapper.selectList(new LambdaQueryWrapper<Item>().in(Item::getId, ids));
        return items.stream().collect(Collectors.toMap(Item::getId, Function.identity(), (a, b) -> a));
    }

    public Map<Integer, Map<String, Object>> userDictMap(Collection<Integer> userIds, boolean includeEmail) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<User> users = userMapper.selectList(new LambdaQueryWrapper<User>().in(User::getId, userIds));
        Map<Integer, Map<String, Object>> result = new LinkedHashMap<>();
        for (User user : users) {
            result.put(user.getId(), user.toDict(includeEmail, appProperties.getAvatarDefault()));
        }
        return result;
    }

    public Map<String, Object> userDict(Integer userId, boolean includeEmail) {
        if (userId == null) {
            return null;
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            return null;
        }
        return user.toDict(includeEmail, appProperties.getAvatarDefault());
    }

    public Set<Integer> existingItemIds(Collection<Integer> itemIds) {
        if (itemIds == null || itemIds.isEmpty()) {
            return Collections.emptySet();
        }
        List<Item> items = itemMapper.selectList(new LambdaQueryWrapper<Item>().in(Item::getId, itemIds));
        return items.stream().map(Item::getId).collect(Collectors.toSet());
    }
}
