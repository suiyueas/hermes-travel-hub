package com.touristattraction.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.entity.Spot;
import com.touristattraction.entity.dto.SpotQueryDTO;
import com.touristattraction.entity.vo.SpotVO;
import com.touristattraction.mapper.SpotMapper;
import com.touristattraction.service.SpotService;
import com.touristattraction.service.recommendation.CrowdEstimator;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
    private final JdbcTemplate jdbcTemplate;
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
        boolean crowdSort = "crowd".equals(query.getSortBy());
        boolean filterCrowd = query.getMaxCrowd() != null;
        Map<Long, Integer> recentBySpot = recentActivityBySpot();

        if (crowdSort || filterCrowd) {
            // 拥挤指数是派生字段：先取全量再筛选/排序，避免分页后再过滤导致漏项
            SpotQueryDTO allQuery = new SpotQueryDTO();
            BeanUtils.copyProperties(query, allQuery);
            allQuery.setPageNum(1);
            allQuery.setPageSize(1000);
            allQuery.calculateOffset();
            List<SpotVO> all = spotMapper.findByCondition(allQuery).stream()
                    .map(spot -> attachCrowd(toVO(spot), recentBySpot))
                    .filter(vo -> !filterCrowd || (vo.getCrowdIndex() != null && vo.getCrowdIndex() <= query.getMaxCrowd()))
                    .collect(Collectors.toList());
            if (crowdSort) {
                all.sort(Comparator.comparingInt(vo -> vo.getCrowdIndex() == null ? 100 : vo.getCrowdIndex()));
            }
            int from = Math.min(query.getOffset(), all.size());
            int to = Math.min(from + query.getPageSize(), all.size());
            return new PageResult<>((long) all.size(), all.subList(from, to), query.getPageNum(), query.getPageSize());
        }

        long total = spotMapper.count(query);
        List<Spot> spots = spotMapper.findByCondition(query);
        List<SpotVO> voList = spots.stream()
                .map(spot -> attachCrowd(toVO(spot), recentBySpot))
                .collect(Collectors.toList());
        return new PageResult<>(total, voList, query.getPageNum(), query.getPageSize());
    }

    /**
     * 近 30 天景点相关活动量：审核通过的点评 + 已发布游记提及。
     * 这是拥挤指数的输入信号，不代表实时人流。
     */
    private Map<Long, Integer> recentActivityBySpot() {
        Map<Long, Integer> counts = new HashMap<>();
        LocalDateTime since = LocalDateTime.now().minusDays(30);
        List<Map<String, Object>> reviewRows = jdbcTemplate.queryForList(
                "SELECT content_id AS sid, COUNT(*) AS c FROM reviews " +
                        "WHERE content_type = 'spot' AND is_approved = 1 AND created_at >= ? GROUP BY content_id",
                since);
        for (Map<String, Object> row : reviewRows) {
            Number sid = (Number) row.get("sid");
            Number count = (Number) row.get("c");
            if (sid != null) counts.merge(sid.longValue(), count == null ? 0 : count.intValue(), Integer::sum);
        }
        List<String> related = jdbcTemplate.queryForList(
                "SELECT related_spot_ids FROM travelogues " +
                        "WHERE status = 'PUBLISHED' AND created_at >= ? AND related_spot_ids IS NOT NULL",
                String.class, since);
        for (String value : related) {
            for (Long id : parseSpotIds(value)) counts.merge(id, 3, Integer::sum);
        }
        return counts;
    }

    private List<Long> parseSpotIds(String raw) {
        List<Long> ids = new ArrayList<>();
        if (raw == null || raw.isBlank()) return ids;
        String value = raw.trim();
        if (value.startsWith("[")) {
            try {
                JsonNode array = objectMapper.readTree(value);
                if (array.isArray()) {
                    for (JsonNode node : array) {
                        if (node.isNumber()) ids.add(node.asLong());
                        else if (node.isTextual() && node.asText().matches("\\d+")) ids.add(Long.valueOf(node.asText()));
                    }
                    return ids;
                }
            } catch (Exception ignored) {
                // 非法 JSON 退化为逗号分隔解析
            }
        }
        for (String part : value.split("[,，\\s]+")) {
            if (part.matches("\\d+")) ids.add(Long.valueOf(part));
        }
        return ids;
    }

    private SpotVO attachCrowd(SpotVO vo, Map<Long, Integer> recentBySpot) {
        int activity = recentBySpot.getOrDefault(vo.getId(), 0);
        int index = CrowdEstimator.estimate(activity, LocalDate.now());
        vo.setCrowdIndex(index);
        vo.setCrowdLabel(CrowdEstimator.label(index));
        return vo;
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
