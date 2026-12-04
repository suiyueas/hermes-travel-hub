package com.touristattraction.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.entity.Food;
import com.touristattraction.entity.dto.FoodQueryDTO;
import com.touristattraction.entity.vo.FoodVO;
import com.touristattraction.mapper.FoodMapper;
import com.touristattraction.service.FoodService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 美食服务实现
 */
@Service
@RequiredArgsConstructor
public class FoodServiceImpl implements FoodService {

    private final FoodMapper foodMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    // 缓存过期时间
    private static final Duration FOODS_TTL = Duration.ofDays(1);

    @Override
    public FoodVO getFoodById(Long id) {
        String cacheKey = "foods:" + id;
        // 尝试从缓存获取
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached instanceof FoodVO) {
            // 缓存命中，刷新 TTL
            redisTemplate.expire(cacheKey, FOODS_TTL.toMillis(), TimeUnit.MILLISECONDS);
            return (FoodVO) cached;
        }
        // 缓存未命中，查询数据库
        Food food = foodMapper.findById(id);
        if (food == null) {
            throw new BusinessException(404, "美食不存在");
        }
        FoodVO vo = toVO(food);
        // 写入缓存
        redisTemplate.opsForValue().set(cacheKey, vo, FOODS_TTL.toMillis(), TimeUnit.MILLISECONDS);
        return vo;
    }

    @Override
    public PageResult<FoodVO> searchFoods(FoodQueryDTO query) {
        query.calculateOffset();
        long total = foodMapper.count(query);
        List<Food> foods = foodMapper.findByCondition(query);
        List<FoodVO> voList = foods.stream().map(this::toVO).collect(Collectors.toList());
        return new PageResult<>(total, voList, query.getPageNum(), query.getPageSize());
    }

    @Override
    public List<FoodVO> getFoodsByCity(String city, Integer limit) {
        String cacheKey = "foods:city:" + city + ":" + limit;
        // 尝试从缓存获取
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached instanceof List<?>) {
            // 缓存命中，刷新 TTL
            redisTemplate.expire(cacheKey, FOODS_TTL.toMillis(), TimeUnit.MILLISECONDS);
            @SuppressWarnings("unchecked")
            List<FoodVO> result = (List<FoodVO>) cached;
            return result;
        }
        // 缓存未命中，查询数据库
        List<FoodVO> result = foodMapper.findByCity(city, limit).stream().map(this::toVO).collect(Collectors.toList());
        // 写入缓存
        redisTemplate.opsForValue().set(cacheKey, result, FOODS_TTL.toMillis(), TimeUnit.MILLISECONDS);
        return result;
    }

    @Override
    public List<FoodVO> getFoodsBySpotId(Long spotId) {
        String cacheKey = "foods:spot:" + spotId;
        // 尝试从缓存获取
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached instanceof List<?>) {
            // 缓存命中，刷新 TTL
            redisTemplate.expire(cacheKey, FOODS_TTL.toMillis(), TimeUnit.MILLISECONDS);
            @SuppressWarnings("unchecked")
            List<FoodVO> result = (List<FoodVO>) cached;
            return result;
        }
        // 缓存未命中，查询数据库
        List<FoodVO> result = foodMapper.findBySpotId(spotId).stream().map(this::toVO).collect(Collectors.toList());
        // 写入缓存
        redisTemplate.opsForValue().set(cacheKey, result, FOODS_TTL.toMillis(), TimeUnit.MILLISECONDS);
        return result;
    }

    private FoodVO toVO(Food food) {
        FoodVO vo = new FoodVO();
        vo.setId(food.getId());
        vo.setName(food.getName());
        vo.setCategory(food.getCategory());
        vo.setCity(food.getCity());
        vo.setSummary(food.getSummary());
        vo.setDetail(food.getDetail());
        vo.setRating(food.getRating());
        vo.setReviewCount(food.getReviewCount());
        vo.setCreatedAt(food.getCreatedAt());
        vo.setUpdatedAt(food.getUpdatedAt());
        // 解析 tags JSON
        if (food.getTags() != null && !food.getTags().isEmpty()) {
            try {
                vo.setTags(objectMapper.readValue(food.getTags(), new TypeReference<List<String>>() {}));
            } catch (Exception e) {
                vo.setTags(Collections.emptyList());
            }
        } else {
            vo.setTags(Collections.emptyList());
        }
        // 解析 images JSON
        if (food.getImages() != null && !food.getImages().isEmpty()) {
            try {
                vo.setImages(objectMapper.readValue(food.getImages(), new TypeReference<List<String>>() {}));
            } catch (Exception e) {
                vo.setImages(Collections.emptyList());
            }
        } else {
            vo.setImages(Collections.emptyList());
        }
        // 解析 relatedSpots JSON
        if (food.getRelatedSpots() != null && !food.getRelatedSpots().isEmpty()) {
            try {
                vo.setRelatedSpots(objectMapper.readValue(food.getRelatedSpots(), new TypeReference<List<Long>>() {}));
            } catch (Exception e) {
                vo.setRelatedSpots(Collections.emptyList());
            }
        } else {
            vo.setRelatedSpots(Collections.emptyList());
        }
        return vo;
    }
}