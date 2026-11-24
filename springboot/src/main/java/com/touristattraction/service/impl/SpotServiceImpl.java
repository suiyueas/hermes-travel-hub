package com.touristattraction.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.entity.Spot;
import com.touristattraction.entity.dto.SpotQueryDTO;
import com.touristattraction.entity.vo.SpotVO;
import com.touristattraction.mapper.SpotMapper;
import com.touristattraction.service.SpotService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 景点服务实现
 */
@Service
@RequiredArgsConstructor
public class SpotServiceImpl implements SpotService {

    private final SpotMapper spotMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    // 缓存过期时间
    private static final Duration SPOTS_TTL = Duration.ofDays(1);
    private static final Duration HOT_SPOTS_TTL = Duration.ofDays(1);

    @Override
    public SpotVO getSpotById(Long id) {
        String cacheKey = "spots:" + id;
        // 尝试从缓存获取
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached instanceof SpotVO) {
            // 缓存命中，刷新 TTL
            redisTemplate.expire(cacheKey, SPOTS_TTL.toMillis(), TimeUnit.MILLISECONDS);
            return (SpotVO) cached;
        }
        // 缓存未命中，查询数据库
        Spot spot = spotMapper.findById(id);
        if (spot == null) {
            throw new BusinessException(404, "景点不存在");
        }
        SpotVO vo = toVO(spot);
        // 写入缓存
        redisTemplate.opsForValue().set(cacheKey, vo, SPOTS_TTL.toMillis(), TimeUnit.MILLISECONDS);
        return vo;
    }

    @Override
    public PageResult<SpotVO> searchSpots(SpotQueryDTO query) {
        query.calculateOffset();
        long total = spotMapper.count(query);
        List<Spot> spots = spotMapper.findByCondition(query);
        List<SpotVO> voList = spots.stream().map(this::toVO).collect(Collectors.toList());
        return new PageResult<>(total, voList, query.getPageNum(), query.getPageSize());
    }

    @Override
    public List<SpotVO> getHotSpots(Integer limit) {
        String cacheKey = "hotSpots:" + limit;
        // 尝试从缓存获取
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached instanceof List<?>) {
            // 缓存命中，刷新 TTL
            redisTemplate.expire(cacheKey, HOT_SPOTS_TTL.toMillis(), TimeUnit.MILLISECONDS);
            @SuppressWarnings("unchecked")
            List<SpotVO> result = (List<SpotVO>) cached;
            return result;
        }
        // 缓存未命中，查询数据库
        List<SpotVO> result = spotMapper.findHotSpots(limit).stream().map(this::toVO).collect(Collectors.toList());
        // 写入缓存
        redisTemplate.opsForValue().set(cacheKey, result, HOT_SPOTS_TTL.toMillis(), TimeUnit.MILLISECONDS);
        return result;
    }

    @Override
    public List<SpotVO> getSpotsByTag(String tag, Integer limit) {
        String cacheKey = "spots:tag:" + tag + ":" + limit;
        // 尝试从缓存获取
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached instanceof List<?>) {
            // 缓存命中，刷新 TTL
            redisTemplate.expire(cacheKey, SPOTS_TTL.toMillis(), TimeUnit.MILLISECONDS);
            @SuppressWarnings("unchecked")
            List<SpotVO> result = (List<SpotVO>) cached;
            return result;
        }
        // 缓存未命中，查询数据库
        List<SpotVO> result = spotMapper.findByTag(tag, limit).stream().map(this::toVO).collect(Collectors.toList());
        // 写入缓存
        redisTemplate.opsForValue().set(cacheKey, result, SPOTS_TTL.toMillis(), TimeUnit.MILLISECONDS);
        return result;
    }

    private SpotVO toVO(Spot spot) {
        SpotVO vo = new SpotVO();
        BeanUtils.copyProperties(spot, vo);
        // 解析 images JSON 字符串为 List<String>
        if (spot.getImages() != null && !spot.getImages().isEmpty()) {
            try {
                vo.setImages(objectMapper.readValue(spot.getImages(), new TypeReference<List<String>>() {}));
            } catch (Exception e) {
                vo.setImages(Collections.emptyList());
            }
        } else {
            vo.setImages(Collections.emptyList());
        }
        return vo;
    }
}
