package com.touristattraction.service.recommendation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 协同过滤推荐服务实现
 * 实现基于用户和基于物品的协同过滤算法
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CollaborativeFilterServiceImpl implements CollaborativeFilterService {

    private final JdbcTemplate jdbcTemplate;

    // 相似度计算权重
    private static final double USER_WEIGHT = 0.6;
    private static final double ITEM_WEIGHT = 0.4;
    private static final int MIN_COMMON_ITEMS = 2; // 最少共同物品数

    @Override
    public CollaborativeFilterResult userBasedRecommend(Long userId, int limit) {
        try {
            // 1. 获取用户行为数据（收藏、评分）
            Map<Long, Set<Long>> userInteractions = getAllUserInteractions();
            Set<Long> targetUserItems = userInteractions.getOrDefault(userId, Collections.emptySet());

            if (targetUserItems.isEmpty()) {
                return CollaborativeFilterResult.builder()
                        .recommendedSpotIds(Collections.emptyList())
                        .spotScores(Collections.emptyMap())
                        .recommendType("USER_BASED")
                        .similarUserCount(0)
                        .confidence(0)
                        .build();
            }

            // 2. 计算用户相似度（余弦相似度）
            Map<Long, Double> userSimilarities = new HashMap<>();
            for (Map.Entry<Long, Set<Long>> entry : userInteractions.entrySet()) {
                if (!entry.getKey().equals(userId)) {
                    double similarity = cosineSimilarity(targetUserItems, entry.getValue());
                    if (similarity > 0.1) { // 过滤低相似度用户
                        userSimilarities.put(entry.getKey(), similarity);
                    }
                }
            }

            // 3. 找到Top-K相似用户
            List<Long> similarUsers = userSimilarities.entrySet().stream()
                    .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                    .limit(20)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());

            // 4. 从相似用户的交互中推荐物品（排除目标用户已交互的）
            Map<Long, Double> candidateScores = new HashMap<>();
            for (Long similarUserId : similarUsers) {
                Set<Long> similarUserItems = userInteractions.getOrDefault(similarUserId, Collections.emptySet());
                double userSimilarity = userSimilarities.get(similarUserId);

                for (Long itemId : similarUserItems) {
                    if (!targetUserItems.contains(itemId)) {
                        candidateScores.merge(itemId, userSimilarity, Double::sum);
                    }
                }
            }

            // 5. 排序并返回Top-N
            List<Long> recommendations = candidateScores.entrySet().stream()
                    .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                    .limit(limit)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());

            // 6. 归一化分数
            double maxScore = candidateScores.values().stream()
                    .mapToDouble(Double::doubleValue)
                    .max()
                    .orElse(1.0);
            Map<Long, Double> normalizedScores = candidateScores.entrySet().stream()
                    .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            e -> e.getValue() / maxScore,
                            (a, b) -> a,
                            LinkedHashMap::new
                    ));

            return CollaborativeFilterResult.builder()
                    .recommendedSpotIds(recommendations)
                    .spotScores(normalizedScores)
                    .recommendType("USER_BASED")
                    .similarUserCount(similarUsers.size())
                    .confidence(similarUsers.isEmpty() ? 0 : 0.7)
                    .build();

        } catch (Exception e) {
            log.error("基于用户的协同过滤推荐失败: userId={}", userId, e);
            return CollaborativeFilterResult.builder()
                    .recommendedSpotIds(Collections.emptyList())
                    .spotScores(Collections.emptyMap())
                    .recommendType("USER_BASED")
                    .similarUserCount(0)
                    .confidence(0)
                    .build();
        }
    }

    @Override
    public CollaborativeFilterResult itemBasedRecommend(Long userId, int limit) {
        try {
            // 1. 获取用户行为数据
            Map<Long, Set<Long>> userInteractions = getAllUserInteractions();
            Set<Long> targetUserItems = userInteractions.getOrDefault(userId, Collections.emptySet());

            if (targetUserItems.isEmpty()) {
                return CollaborativeFilterResult.builder()
                        .recommendedSpotIds(Collections.emptyList())
                        .spotScores(Collections.emptyMap())
                        .recommendType("ITEM_BASED")
                        .similarUserCount(0)
                        .confidence(0)
                        .build();
            }

            // 2. 获取所有物品的交互数据
            Map<Long, Set<Long>> itemInteractions = getAllItemInteractions();

            // 3. 计算物品相似度
            Map<Long, Double> candidateScores = new HashMap<>();
            for (Long targetItem : targetUserItems) {
                Set<Long> targetItemUsers = itemInteractions.getOrDefault(targetItem, Collections.emptySet());

                for (Map.Entry<Long, Set<Long>> entry : itemInteractions.entrySet()) {
                    Long candidateItem = entry.getKey();
                    if (!targetUserItems.contains(candidateItem)) {
                        Set<Long> candidateItemUsers = entry.getValue();
                        double similarity = cosineSimilarity(targetItemUsers, candidateItemUsers);
                        if (similarity > 0.1) {
                            candidateScores.merge(candidateItem, similarity, Double::sum);
                        }
                    }
                }
            }

            // 4. 排序并返回Top-N
            List<Long> recommendations = candidateScores.entrySet().stream()
                    .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                    .limit(limit)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());

            // 5. 归一化分数
            double maxScore = candidateScores.values().stream()
                    .mapToDouble(Double::doubleValue)
                    .max()
                    .orElse(1.0);
            Map<Long, Double> normalizedScores = candidateScores.entrySet().stream()
                    .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            e -> e.getValue() / maxScore,
                            (a, b) -> a,
                            LinkedHashMap::new
                    ));

            return CollaborativeFilterResult.builder()
                    .recommendedSpotIds(recommendations)
                    .spotScores(normalizedScores)
                    .recommendType("ITEM_BASED")
                    .similarUserCount(0)
                    .confidence(0.6)
                    .build();

        } catch (Exception e) {
            log.error("基于物品的协同过滤推荐失败: userId={}", userId, e);
            return CollaborativeFilterResult.builder()
                    .recommendedSpotIds(Collections.emptyList())
                    .spotScores(Collections.emptyMap())
                    .recommendType("ITEM_BASED")
                    .similarUserCount(0)
                    .confidence(0)
                    .build();
        }
    }

    @Override
    public CollaborativeFilterResult hybridRecommend(Long userId, int limit) {
        try {
            // 1. 获取用户协同和物品协同的结果
            CollaborativeFilterResult userBased = userBasedRecommend(userId, limit);
            CollaborativeFilterResult itemBased = itemBasedRecommend(userId, limit);

            // 2. 合并结果（加权融合）
            Map<Long, Double> mergedScores = new HashMap<>();

            // 用户协同权重
            for (Map.Entry<Long, Double> entry : userBased.getSpotScores().entrySet()) {
                mergedScores.merge(entry.getKey(), entry.getValue() * USER_WEIGHT, Double::sum);
            }

            // 物品协同权重
            for (Map.Entry<Long, Double> entry : itemBased.getSpotScores().entrySet()) {
                mergedScores.merge(entry.getKey(), entry.getValue() * ITEM_WEIGHT, Double::sum);
            }

            // 3. 排序并返回Top-N
            List<Long> recommendations = mergedScores.entrySet().stream()
                    .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                    .limit(limit)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());

            // 4. 归一化分数
            double maxScore = mergedScores.values().stream()
                    .mapToDouble(Double::doubleValue)
                    .max()
                    .orElse(1.0);
            Map<Long, Double> normalizedScores = mergedScores.entrySet().stream()
                    .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            e -> e.getValue() / maxScore,
                            (a, b) -> a,
                            LinkedHashMap::new
                    ));

            return CollaborativeFilterResult.builder()
                    .recommendedSpotIds(recommendations)
                    .spotScores(normalizedScores)
                    .recommendType("HYBRID")
                    .similarUserCount(userBased.getSimilarUserCount())
                    .confidence(Math.max(userBased.getConfidence(), itemBased.getConfidence()))
                    .build();

        } catch (Exception e) {
            log.error("混合协同过滤推荐失败: userId={}", userId, e);
            return CollaborativeFilterResult.builder()
                    .recommendedSpotIds(Collections.emptyList())
                    .spotScores(Collections.emptyMap())
                    .recommendType("HYBRID")
                    .similarUserCount(0)
                    .confidence(0)
                    .build();
        }
    }

    @Override
    public double calculateUserSimilarity(Long userId1, Long userId2) {
        try {
            Map<Long, Set<Long>> userInteractions = getAllUserInteractions();
            Set<Long> items1 = userInteractions.getOrDefault(userId1, Collections.emptySet());
            Set<Long> items2 = userInteractions.getOrDefault(userId2, Collections.emptySet());
            return cosineSimilarity(items1, items2);
        } catch (Exception e) {
            log.error("计算用户相似度失败: userId1={}, userId2={}", userId1, userId2, e);
            return 0;
        }
    }

    @Override
    public double calculateItemSimilarity(Long spotId1, Long spotId2) {
        try {
            Map<Long, Set<Long>> itemInteractions = getAllItemInteractions();
            Set<Long> users1 = itemInteractions.getOrDefault(spotId1, Collections.emptySet());
            Set<Long> users2 = itemInteractions.getOrDefault(spotId2, Collections.emptySet());
            return cosineSimilarity(users1, users2);
        } catch (Exception e) {
            log.error("计算物品相似度失败: spotId1={}, spotId2={}", spotId1, spotId2, e);
            return 0;
        }
    }

    @Override
    public List<Long> getSimilarUsers(Long userId, int limit) {
        try {
            Map<Long, Set<Long>> userInteractions = getAllUserInteractions();
            Set<Long> targetUserItems = userInteractions.getOrDefault(userId, Collections.emptySet());

            return userInteractions.entrySet().stream()
                    .filter(entry -> !entry.getKey().equals(userId))
                    .map(entry -> Map.entry(entry.getKey(), cosineSimilarity(targetUserItems, entry.getValue())))
                    .filter(entry -> entry.getValue() > 0.1)
                    .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                    .limit(limit)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("获取相似用户失败: userId={}", userId, e);
            return Collections.emptyList();
        }
    }

    @Override
    public List<Long> getSimilarItems(Long spotId, int limit) {
        try {
            Map<Long, Set<Long>> itemInteractions = getAllItemInteractions();
            Set<Long> targetItemUsers = itemInteractions.getOrDefault(spotId, Collections.emptySet());

            return itemInteractions.entrySet().stream()
                    .filter(entry -> !entry.getKey().equals(spotId))
                    .map(entry -> Map.entry(entry.getKey(), cosineSimilarity(targetItemUsers, entry.getValue())))
                    .filter(entry -> entry.getValue() > 0.1)
                    .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                    .limit(limit)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("获取相似物品失败: spotId={}", spotId, e);
            return Collections.emptyList();
        }
    }

    /**
     * 获取所有用户的行为数据（收藏+评分）
     */
    private Map<Long, Set<Long>> getAllUserInteractions() {
        Map<Long, Set<Long>> userInteractions = new HashMap<>();

        try {
            // 1. 收藏数据
            List<Map<String, Object>> favorites = jdbcTemplate.queryForList(
                    "SELECT user_id, spot_id FROM favorites WHERE spot_id IS NOT NULL");
            for (Map<String, Object> row : favorites) {
                Long userId = ((Number) row.get("user_id")).longValue();
                Long spotId = ((Number) row.get("spot_id")).longValue();
                userInteractions.computeIfAbsent(userId, k -> new HashSet<>()).add(spotId);
            }

            // 2. 评分数据（Review）
            List<Map<String, Object>> reviews = jdbcTemplate.queryForList(
                    "SELECT user_id, spot_id FROM reviews WHERE is_approved = 1 AND rating >= 4");
            for (Map<String, Object> row : reviews) {
                Long userId = ((Number) row.get("user_id")).longValue();
                Long spotId = ((Number) row.get("spot_id")).longValue();
                userInteractions.computeIfAbsent(userId, k -> new HashSet<>()).add(spotId);
            }

            // 3. 游记关联数据
            List<Map<String, Object>> travelogues = jdbcTemplate.queryForList(
                    "SELECT user_id, related_spot_ids FROM travelogues WHERE status = 'PUBLISHED' AND related_spot_ids IS NOT NULL");
            for (Map<String, Object> row : travelogues) {
                Long userId = ((Number) row.get("user_id")).longValue();
                String spotIdsJson = (String) row.get("related_spot_ids");
                if (spotIdsJson != null && !spotIdsJson.isEmpty()) {
                    try {
                        // 解析JSON数组
                        String[] spotIdStrs = spotIdsJson.replaceAll("[\\[\\]\"]", "").split(",");
                        for (String spotIdStr : spotIdStrs) {
                            Long spotId = Long.parseLong(spotIdStr.trim());
                            userInteractions.computeIfAbsent(userId, k -> new HashSet<>()).add(spotId);
                        }
                    } catch (Exception ignored) {}
                }
            }

        } catch (Exception e) {
            log.error("获取用户行为数据失败", e);
        }

        return userInteractions;
    }

    /**
     * 获取所有物品的交互数据（哪些用户交互了该物品）
     */
    private Map<Long, Set<Long>> getAllItemInteractions() {
        Map<Long, Set<Long>> itemInteractions = new HashMap<>();

        try {
            // 1. 收藏数据
            List<Map<String, Object>> favorites = jdbcTemplate.queryForList(
                    "SELECT user_id, spot_id FROM favorites WHERE spot_id IS NOT NULL");
            for (Map<String, Object> row : favorites) {
                Long userId = ((Number) row.get("user_id")).longValue();
                Long spotId = ((Number) row.get("spot_id")).longValue();
                itemInteractions.computeIfAbsent(spotId, k -> new HashSet<>()).add(userId);
            }

            // 2. 评分数据
            List<Map<String, Object>> reviews = jdbcTemplate.queryForList(
                    "SELECT user_id, spot_id FROM reviews WHERE is_approved = 1 AND rating >= 4");
            for (Map<String, Object> row : reviews) {
                Long userId = ((Number) row.get("user_id")).longValue();
                Long spotId = ((Number) row.get("spot_id")).longValue();
                itemInteractions.computeIfAbsent(spotId, k -> new HashSet<>()).add(userId);
            }

        } catch (Exception e) {
            log.error("获取物品交互数据失败", e);
        }

        return itemInteractions;
    }

    /**
     * 计算余弦相似度
     */
    private double cosineSimilarity(Set<Long> set1, Set<Long> set2) {
        if (set1.isEmpty() || set2.isEmpty()) {
            return 0;
        }

        // 计算交集
        Set<Long> intersection = new HashSet<>(set1);
        intersection.retainAll(set2);

        if (intersection.size() < MIN_COMMON_ITEMS) {
            return 0;
        }

        // 余弦相似度 = |A ∩ B| / sqrt(|A| * |B|)
        double similarity = (double) intersection.size() /
                Math.sqrt((double) set1.size() * set2.size());

        return Math.min(1.0, Math.max(0.0, similarity));
    }
}
