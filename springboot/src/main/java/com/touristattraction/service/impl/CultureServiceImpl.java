package com.touristattraction.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.entity.Culture;
import com.touristattraction.entity.dto.CultureQueryDTO;
import com.touristattraction.entity.vo.CultureVO;
import com.touristattraction.mapper.CultureMapper;
import com.touristattraction.service.CultureService;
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
 * 文化内容服务实现
 */
@Service
@RequiredArgsConstructor
public class CultureServiceImpl implements CultureService {

    private final CultureMapper cultureMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    // 缓存过期时间
    private static final Duration CULTURES_TTL = Duration.ofDays(1);

    @Override
    public CultureVO getCultureById(Long id) {
        String cacheKey = "cultures:" + id;
        // 尝试从缓存获取
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached instanceof CultureVO) {
            // 缓存命中，刷新 TTL
            redisTemplate.expire(cacheKey, CULTURES_TTL.toMillis(), TimeUnit.MILLISECONDS);
            return (CultureVO) cached;
        }
        // 缓存未命中，查询数据库
        Culture culture = cultureMapper.findById(id);
        if (culture == null) {
            throw new BusinessException(404, "文化内容不存在");
        }
        CultureVO vo = toVO(culture);
        // 写入缓存
        redisTemplate.opsForValue().set(cacheKey, vo, CULTURES_TTL.toMillis(), TimeUnit.MILLISECONDS);
        return vo;
    }

    @Override
    public PageResult<CultureVO> searchCultures(CultureQueryDTO query) {
        query.calculateOffset();
        long total = cultureMapper.count(query);
        List<Culture> cultures = cultureMapper.findByCondition(query);
        List<CultureVO> voList = cultures.stream().map(this::toVO).collect(Collectors.toList());
        return new PageResult<>(total, voList, query.getPageNum(), query.getPageSize());
    }

    @Override
    public List<CultureVO> getCulturesByCategory(String category, Integer limit) {
        String cacheKey = "cultures:cat:" + category + ":" + limit;
        // 尝试从缓存获取
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached instanceof List<?>) {
            // 缓存命中，刷新 TTL
            redisTemplate.expire(cacheKey, CULTURES_TTL.toMillis(), TimeUnit.MILLISECONDS);
            @SuppressWarnings("unchecked")
            List<CultureVO> result = (List<CultureVO>) cached;
            return result;
        }
        // 缓存未命中，查询数据库
        List<CultureVO> result = cultureMapper.findByCategory(category, limit).stream().map(this::toVO).collect(Collectors.toList());
        // 写入缓存
        redisTemplate.opsForValue().set(cacheKey, result, CULTURES_TTL.toMillis(), TimeUnit.MILLISECONDS);
        return result;
    }

    @Override
    public List<CultureVO> getCulturesBySpotId(Long spotId) {
        String cacheKey = "cultures:spot:" + spotId;
        // 尝试从缓存获取
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached instanceof List<?>) {
            // 缓存命中，刷新 TTL
            redisTemplate.expire(cacheKey, CULTURES_TTL.toMillis(), TimeUnit.MILLISECONDS);
            @SuppressWarnings("unchecked")
            List<CultureVO> result = (List<CultureVO>) cached;
            return result;
        }
        // 缓存未命中，查询数据库
        List<CultureVO> result = cultureMapper.findBySpotId(spotId).stream().map(this::toVO).collect(Collectors.toList());
        // 写入缓存
        redisTemplate.opsForValue().set(cacheKey, result, CULTURES_TTL.toMillis(), TimeUnit.MILLISECONDS);
        return result;
    }

    @Override
    public void incrementViews(Long id) {
        cultureMapper.incrementViews(id);
        // 清除缓存
        redisTemplate.delete("cultures:" + id);
    }

    private CultureVO toVO(Culture culture) {
        CultureVO vo = new CultureVO();
        vo.setId(culture.getId());
        vo.setTitle(culture.getTitle());
        vo.setCategory(culture.getCategory());
        vo.setRegion(culture.getRegion());
        vo.setEra(culture.getEra());
        vo.setStatus(culture.getStatus());
        vo.setViews(culture.getViews() != null ? culture.getViews() : 0);
        vo.setFavoritesCount(culture.getFavoritesCount() != null ? culture.getFavoritesCount() : 0);
        vo.setExperienceCount(culture.getExperienceCount() != null ? culture.getExperienceCount() : 0);
        vo.setContent(culture.getContent());
        vo.setDetail(culture.getDetail());
        vo.setRating(culture.getRating());
        vo.setReviewCount(culture.getReviewCount());
        vo.setCreatedAt(culture.getCreatedAt());
        vo.setUpdatedAt(culture.getUpdatedAt());
        // 解析 tags JSON
        if (culture.getTags() != null && !culture.getTags().isEmpty()) {
            try {
                vo.setTags(objectMapper.readValue(culture.getTags(), new TypeReference<List<String>>() {}));
            } catch (Exception e) {
                vo.setTags(Collections.emptyList());
            }
        } else {
            vo.setTags(Collections.emptyList());
        }
        // 解析 inheritors JSON
        if (culture.getInheritors() != null && !culture.getInheritors().isEmpty()) {
            try {
                vo.setInheritors(objectMapper.readValue(culture.getInheritors(), new TypeReference<List<String>>() {}));
            } catch (Exception e) {
                vo.setInheritors(Collections.emptyList());
            }
        } else {
            vo.setInheritors(Collections.emptyList());
        }
        // 解析 images JSON
        if (culture.getImages() != null && !culture.getImages().isEmpty()) {
            try {
                vo.setImages(objectMapper.readValue(culture.getImages(), new TypeReference<List<String>>() {}));
            } catch (Exception e) {
                vo.setImages(Collections.emptyList());
            }
        } else {
            vo.setImages(Collections.emptyList());
        }
        // 解析 relatedSpots JSON
        if (culture.getRelatedSpots() != null && !culture.getRelatedSpots().isEmpty()) {
            try {
                vo.setRelatedSpots(objectMapper.readValue(culture.getRelatedSpots(), new TypeReference<List<Long>>() {}));
            } catch (Exception e) {
                vo.setRelatedSpots(Collections.emptyList());
            }
        } else {
            vo.setRelatedSpots(Collections.emptyList());
        }
        // 解析 timeline JSON
        if (culture.getTimeline() != null && !culture.getTimeline().isEmpty()) {
            try {
                vo.setTimeline(objectMapper.readValue(culture.getTimeline(), new TypeReference<List<Object>>() {}));
            } catch (Exception e) {
                vo.setTimeline(Collections.emptyList());
            }
        } else {
            vo.setTimeline(Collections.emptyList());
        }
        return vo;
    }
}