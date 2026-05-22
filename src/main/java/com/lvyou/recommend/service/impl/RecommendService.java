package com.lvyou.recommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lvyou.recommend.common.exception.ApiException;
import com.lvyou.recommend.entity.Item;
import com.lvyou.recommend.entity.User;
import com.lvyou.recommend.entity.UserBehavior;
import com.lvyou.recommend.entity.UserRating;
import com.lvyou.recommend.mapper.ItemMapper;
import com.lvyou.recommend.mapper.UserBehaviorMapper;
import com.lvyou.recommend.mapper.UserRatingMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
public class RecommendService {

    private final ItemMapper itemMapper;
    private final UserBehaviorMapper userBehaviorMapper;
    private final UserRatingMapper userRatingMapper;
    private final CommonLookupService commonLookupService;

    public RecommendService(ItemMapper itemMapper,
                            UserBehaviorMapper userBehaviorMapper,
                            UserRatingMapper userRatingMapper,
                            CommonLookupService commonLookupService) {
        this.itemMapper = itemMapper;
        this.userBehaviorMapper = userBehaviorMapper;
        this.userRatingMapper = userRatingMapper;
        this.commonLookupService = commonLookupService;
    }

    public Map<String, Object> personalized(User user, int page, int perPage) {
        try {
            List<Item> recommendations = getPersonalizedRecommendations(user.getId(), perPage * 2);
            int start = Math.max((page - 1) * perPage, 0);
            int end = Math.min(start + perPage, recommendations.size());
            List<Item> pageItems = start >= recommendations.size() ? List.of() : recommendations.subList(start, end);

            Map<Integer, String> categoryNameMap = commonLookupService.categoryNameMap(
                pageItems.stream().map(Item::getCategoryId).collect(Collectors.toSet())
            );

            List<Map<String, Object>> data = new ArrayList<>();
            for (int i = 0; i < pageItems.size(); i++) {
                Item item = pageItems.get(i);
                Map<String, Object> itemDict = item.toDict(false, categoryNameMap.get(item.getCategoryId()));
                double score = Math.max(0.9 - (i * 0.05), 0.5);
                itemDict.put("similarity_score", Math.round(score * 1000D) / 1000D);
                data.add(itemDict);
            }

            int total = recommendations.size();
            int pages = total == 0 ? 0 : (total + perPage - 1) / perPage;

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("recommendations", data);
            response.put("total", total);
            response.put("page", page);
            response.put("per_page", perPage);
            response.put("pages", pages);
            return response;
        } catch (Exception e) {
            return fallbackPersonalized(user, page, perPage);
        }
    }

    private Map<String, Object> fallbackPersonalized(User user, int page, int perPage) {
        List<UserBehavior> behaviors = userBehaviorMapper.selectList(new LambdaQueryWrapper<UserBehavior>().eq(UserBehavior::getUserId, user.getId()));
        Set<Integer> categoryIds = new HashSet<>();
        if (!behaviors.isEmpty()) {
            Set<Integer> itemIds = behaviors.stream().map(UserBehavior::getItemId).collect(Collectors.toSet());
            Map<Integer, Item> itemMap = commonLookupService.itemMap(itemIds);
            itemMap.values().forEach(item -> categoryIds.add(item.getCategoryId()));
        }

        LambdaQueryWrapper<Item> wrapper = new LambdaQueryWrapper<Item>().eq(Item::getStatus, 1);
        if (!categoryIds.isEmpty()) {
            wrapper.in(Item::getCategoryId, categoryIds);
        }
        wrapper.orderByDesc(Item::getHotScore);

        Page<Item> resultPage = itemMapper.selectPage(new Page<>(page, perPage), wrapper);
        List<Item> records = resultPage.getRecords();
        Map<Integer, String> categoryNameMap = commonLookupService.categoryNameMap(
            records.stream().map(Item::getCategoryId).collect(Collectors.toSet())
        );

        List<Map<String, Object>> items = new ArrayList<>();
        for (Item item : records) {
            Map<String, Object> itemDict = item.toDict(false, categoryNameMap.get(item.getCategoryId()));
            double score = ThreadLocalRandom.current().nextDouble(0.6, 0.8);
            itemDict.put("similarity_score", Math.round(score * 1000D) / 1000D);
            items.add(itemDict);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("recommendations", items);
        response.put("total", resultPage.getTotal());
        response.put("page", resultPage.getCurrent());
        response.put("per_page", resultPage.getSize());
        response.put("pages", resultPage.getPages());
        return response;
    }

    public Map<String, Object> itemBased(int itemId) {
        Item item = itemMapper.selectById(itemId);
        if (item == null) {
            throw new ApiException(404, "物品不存在");
        }

        List<Item> similar = itemMapper.selectList(new LambdaQueryWrapper<Item>()
            .eq(Item::getCategoryId, item.getCategoryId())
            .ne(Item::getId, itemId)
            .eq(Item::getStatus, 1)
            .orderByDesc(Item::getHotScore)
            .last("LIMIT 20"));

        Map<Integer, String> categoryNameMap = commonLookupService.categoryNameMap(
            collectCategoryIds(similar, item)
        );

        List<Map<String, Object>> recommendations = new ArrayList<>();
        for (Item similarItem : similar) {
            Map<String, Object> dict = similarItem.toDict(false, categoryNameMap.get(similarItem.getCategoryId()));
            double basePrice = item.getPrice() == null ? 0D : item.getPrice().doubleValue();
            double comparePrice = similarItem.getPrice() == null ? 0D : similarItem.getPrice().doubleValue();
            double priceDiff = Math.abs(comparePrice - basePrice);
            double similarity = 1.0 - Math.min(priceDiff / 100.0, 1.0);
            dict.put("similarity_score", Math.round(similarity * 100D) / 100D);
            recommendations.add(dict);
        }

        recommendations.sort((a, b) -> Double.compare(
            (Double) b.getOrDefault("similarity_score", 0D),
            (Double) a.getOrDefault("similarity_score", 0D)
        ));
        if (recommendations.size() > 10) {
            recommendations = recommendations.subList(0, 10);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("item", item.toDict(true, categoryNameMap.get(item.getCategoryId())));
        response.put("recommendations", recommendations);
        return response;
    }

    public Map<String, Object> popular(Integer categoryId, int limit) {
        int safeLimit = limit <= 0 ? 20 : limit;
        LambdaQueryWrapper<Item> wrapper = new LambdaQueryWrapper<Item>().eq(Item::getStatus, 1);
        if (categoryId != null) {
            wrapper.eq(Item::getCategoryId, categoryId);
        }
        wrapper.orderByDesc(Item::getHotScore).last("LIMIT " + safeLimit);
        List<Item> items = itemMapper.selectList(wrapper);

        Map<Integer, String> categoryNameMap = commonLookupService.categoryNameMap(
            items.stream().map(Item::getCategoryId).collect(Collectors.toSet())
        );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("items", items.stream().map(item -> item.toDict(false, categoryNameMap.get(item.getCategoryId()))).collect(Collectors.toList()));
        response.put("total", items.size());
        return response;
    }

    public Map<String, Object> newest(int limit) {
        int safeLimit = limit <= 0 ? 20 : limit;
        List<Item> items = itemMapper.selectList(new LambdaQueryWrapper<Item>()
            .eq(Item::getStatus, 1)
            .orderByDesc(Item::getCreatedAt)
            .last("LIMIT " + safeLimit));

        Map<Integer, String> categoryNameMap = commonLookupService.categoryNameMap(
            items.stream().map(Item::getCategoryId).collect(Collectors.toSet())
        );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("items", items.stream().map(item -> item.toDict(false, categoryNameMap.get(item.getCategoryId()))).collect(Collectors.toList()));
        response.put("total", items.size());
        return response;
    }

    public List<Item> getPersonalizedRecommendations(Integer userId, int numRecommendations) {
        Map<Integer, Map<Integer, Double>> userItemMatrix = buildUserItemMatrix();
        Map<Integer, Map<Integer, Double>> similarityMatrix = buildSimilarityMatrix(userItemMatrix);

        Set<Integer> interacted = userItemMatrix.getOrDefault(userId, Map.of()).keySet();
        if (interacted.isEmpty()) {
            return itemMapper.selectList(new LambdaQueryWrapper<Item>()
                .eq(Item::getStatus, 1)
                .orderByDesc(Item::getHotScore)
                .last("LIMIT " + numRecommendations));
        }

        List<Item> allItems = itemMapper.selectList(new LambdaQueryWrapper<Item>().eq(Item::getStatus, 1));

        List<ScoredItem> scored = new ArrayList<>();
        for (Item item : allItems) {
            double score = predictUserItemScore(userId, item.getId(), userItemMatrix, similarityMatrix);
            if (score > 0) {
                scored.add(new ScoredItem(item, score));
            }
        }

        scored.sort(Comparator.comparingDouble(ScoredItem::score).reversed());

        return scored.stream().limit(numRecommendations).map(ScoredItem::item).collect(Collectors.toList());
    }

    private Map<Integer, Map<Integer, Double>> buildUserItemMatrix() {
        List<UserBehavior> behaviors = userBehaviorMapper.selectList(new LambdaQueryWrapper<>());
        List<UserRating> ratings = userRatingMapper.selectList(new LambdaQueryWrapper<>());

        Map<String, Double> behaviorWeights = Map.of(
            "view", 1.0,
            "like", 3.0,
            "collect", 4.0,
            "comment", 2.5,
            "rate", 5.0
        );

        Map<Integer, Map<Integer, Double>> matrix = new HashMap<>();

        for (UserBehavior behavior : behaviors) {
            matrix.computeIfAbsent(behavior.getUserId(), k -> new HashMap<>());
            Map<Integer, Double> itemScores = matrix.get(behavior.getUserId());
            double weight = behaviorWeights.getOrDefault(behavior.getBehaviorType(), 1.0);
            itemScores.merge(behavior.getItemId(), weight, Double::sum);
        }

        for (UserRating rating : ratings) {
            matrix.computeIfAbsent(rating.getUserId(), k -> new HashMap<>());
            matrix.get(rating.getUserId()).put(rating.getItemId(), rating.getRating() * 2.0);
        }

        return matrix;
    }

    private Map<Integer, Map<Integer, Double>> buildSimilarityMatrix(Map<Integer, Map<Integer, Double>> userItemMatrix) {
        Map<Integer, Map<Integer, Double>> itemUserMatrix = new HashMap<>();
        for (Map.Entry<Integer, Map<Integer, Double>> userEntry : userItemMatrix.entrySet()) {
            Integer userId = userEntry.getKey();
            for (Map.Entry<Integer, Double> itemEntry : userEntry.getValue().entrySet()) {
                itemUserMatrix.computeIfAbsent(itemEntry.getKey(), k -> new HashMap<>());
                itemUserMatrix.get(itemEntry.getKey()).put(userId, itemEntry.getValue());
            }
        }

        List<Integer> itemIds = new ArrayList<>(itemUserMatrix.keySet());
        Map<Integer, Map<Integer, Double>> similarityMatrix = new HashMap<>();

        for (int i = 0; i < itemIds.size(); i++) {
            int item1 = itemIds.get(i);
            similarityMatrix.computeIfAbsent(item1, k -> new HashMap<>()).put(item1, 1.0);
            for (int j = i + 1; j < itemIds.size(); j++) {
                int item2 = itemIds.get(j);
                double similarity = cosineSimilarity(itemUserMatrix.get(item1), itemUserMatrix.get(item2));
                similarityMatrix.computeIfAbsent(item1, k -> new HashMap<>()).put(item2, similarity);
                similarityMatrix.computeIfAbsent(item2, k -> new HashMap<>()).put(item1, similarity);
            }
        }

        return similarityMatrix;
    }

    private double cosineSimilarity(Map<Integer, Double> item1Ratings, Map<Integer, Double> item2Ratings) {
        Set<Integer> commonUsers = new HashSet<>(item1Ratings.keySet());
        commonUsers.retainAll(item2Ratings.keySet());

        if (commonUsers.isEmpty()) {
            return 0.0;
        }

        double dot = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;
        for (Integer userId : commonUsers) {
            double r1 = item1Ratings.get(userId);
            double r2 = item2Ratings.get(userId);
            dot += r1 * r2;
            norm1 += r1 * r1;
            norm2 += r2 * r2;
        }

        if (norm1 == 0 || norm2 == 0) {
            return 0.0;
        }
        return dot / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }

    private double predictUserItemScore(Integer userId,
                                        Integer itemId,
                                        Map<Integer, Map<Integer, Double>> userItemMatrix,
                                        Map<Integer, Map<Integer, Double>> similarityMatrix) {
        Map<Integer, Double> userRatings = userItemMatrix.getOrDefault(userId, Map.of());
        if (userRatings.isEmpty()) {
            return 0.0;
        }

        Map<Integer, Double> targetSimilarities = similarityMatrix.getOrDefault(itemId, Map.of());

        double numerator = 0.0;
        double denominator = 0.0;

        for (Map.Entry<Integer, Double> ratingEntry : userRatings.entrySet()) {
            Integer ratedItem = ratingEntry.getKey();
            Double rating = ratingEntry.getValue();
            double similarity = targetSimilarities.getOrDefault(ratedItem, 0.0);
            if (similarity > 0) {
                numerator += similarity * rating;
                denominator += Math.abs(similarity);
            }
        }

        if (denominator == 0) {
            return 0.0;
        }
        return numerator / denominator;
    }

    private Set<Integer> collectCategoryIds(Collection<Item> items, Item current) {
        Set<Integer> ids = items.stream().map(Item::getCategoryId).collect(Collectors.toSet());
        ids.add(current.getCategoryId());
        return ids;
    }

    private record ScoredItem(Item item, double score) {
    }
}
