package com.touristattraction.service.impl;

import com.touristattraction.entity.Spot;
import com.touristattraction.mapper.SpotMapper;
import com.touristattraction.service.DeepSeekService;
import com.touristattraction.service.WeatherService;
import com.touristattraction.system.config.WeatherConfig;
import com.touristattraction.system.exception.BusinessException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class WeatherServiceImpl implements WeatherService {

    private final SpotMapper spotMapper;
    private final WeatherConfig weatherConfig;
    private final DeepSeekService deepSeekService;
    private final RedisTemplate<String, Object> redisTemplate;
    /** 熔断器注册中心（weather 实例配置见 application.yml） */
    private final CircuitBreakerRegistry circuitBreakerRegistry;

    /** 天气数据变化较慢，按城市缓存 10 分钟，显著降低高德天气 API 调用量 */
    private static final Duration WEATHER_TTL = Duration.ofMinutes(10);
    /** 穿搭建议依赖 DeepSeek（付费），按城市+天气状况缓存 1 小时 */
    private static final Duration OUTFIT_TTL = Duration.ofHours(1);

    /** 一级本地缓存：Redis 故障时仍能命中，避免直接打爆高德配额 */
    private static class LocalEntry {
        final Map<String, Object> data;
        final long expireAt;
        LocalEntry(Map<String, Object> data, long ttlMillis) {
            this.data = data;
            this.expireAt = System.currentTimeMillis() + ttlMillis;
        }
    }
    private final ConcurrentHashMap<String, LocalEntry> localCache = new ConcurrentHashMap<>();
    /** Redis 不可用时的本地每日计数兜底 */
    private final AtomicInteger localDailyCount = new AtomicInteger();
    private volatile String localQuotaDay = LocalDate.now().toString();

    @Override
    public Map<String, Object> getWeatherBySpotId(Long spotId) {
        Spot spot = spotMapper.findById(spotId);
        if (spot == null) {
            throw new BusinessException(404, "景点不存在");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("spotId", spotId);
        result.put("spotName", spot.getName());
        result.put("city", spot.getCity());

        if (weatherConfig.getApiKey() == null || weatherConfig.getApiKey().isEmpty()) {
            result.put("weather", null);
            result.put("outfitAdvice", "请配置天气 API 密钥");
            return result;
        }

        try {
            Map<String, Object> weatherData = fetchWeather(spot.getCity());
            result.put("weather", weatherData);

            if (weatherData != null) {
                String outfitAdvice = generateOutfitAdvice(spot.getCity(), weatherData);
                result.put("outfitAdvice", outfitAdvice);
            }
        } catch (Exception e) {
            log.error("获取天气信息失败: {}", e.getMessage());
            result.put("weather", null);
            result.put("outfitAdvice", "天气信息获取失败");
        }

        return result;
    }

    private Map<String, Object> fetchWeather(String city) {
        String cacheKey = "weather:city:" + city;

        // 一级缓存：本地内存（Redis 故障时仍生效）
        LocalEntry local = localCache.get(cacheKey);
        long localTtl = Duration.ofMinutes(Math.max(1, weatherConfig.getLocalCacheMinutes())).toMillis();
        if (local != null && System.currentTimeMillis() < local.expireAt) return local.data;

        // 二级缓存：Redis
        try {
            Object cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached instanceof Map<?, ?> map) {
                Map<String, Object> hit = new LinkedHashMap<>();
                for (Map.Entry<?, ?> e : map.entrySet()) {
                    hit.put(String.valueOf(e.getKey()), e.getValue());
                }
                localCache.put(cacheKey, new LocalEntry(hit, localTtl));
                return hit;
            }
        } catch (Exception e) {
            log.debug("天气缓存读取失败，回源高德 API: {}", e.getMessage());
        }

        // 配额硬上限：当日已超限则不再请求高德，返回本地过期缓存或 null
        if (!acquireQuota()) {
            log.warn("今日高德天气 API 调用已达上限 {} 次，已停止调用", weatherConfig.getDailyQuota());
            return local != null ? local.data : null;
        }

        // 用熔断器包裹真实调用：高德持续异常时快速失败，避免每次请求都等待超时
        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("weather");
        try {
            Map<String, Object> weatherInfo = cb.executeSupplier(() -> requestAmapWeather(city));
            if (weatherInfo != null) {
                localCache.put(cacheKey, new LocalEntry(weatherInfo, localTtl));
                try {
                    redisTemplate.opsForValue().set(cacheKey, weatherInfo, WEATHER_TTL);
                } catch (Exception e) {
                    log.debug("天气缓存写入失败: {}", e.getMessage());
                }
            }
            return weatherInfo;
        } catch (CallNotPermittedException e) {
            // 熔断打开：降级返回过期的本地缓存，不阻塞用户请求
            log.warn("高德天气服务熔断已打开，返回本地缓存数据");
            return local != null ? local.data : null;
        } catch (Exception e) {
            log.error("调用高德天气 API 失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 调用高德天气 API 并解析结果（异常直接抛出，交由熔断器记录失败）
     */
    private Map<String, Object> requestAmapWeather(String city) {
        String url = weatherConfig.getBaseUrl() + "/weather/weatherInfo";
        Map<String, Object> response = WebClient.create()
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path(url)
                        .queryParam("key", weatherConfig.getApiKey())
                        .queryParam("city", city)
                        .queryParam("extensions", "base")
                        .build())
                .retrieve()
                .bodyToMono(Map.class)
                .block(Duration.ofSeconds(10));

        if (response != null && "1".equals(response.get("status"))) {
            Object livesObj = response.get("lives");
            if (livesObj instanceof List<?> livesList && !livesList.isEmpty()) {
                Map<String, Object> liveData = (Map<String, Object>) livesList.get(0);
                Map<String, Object> weatherInfo = new LinkedHashMap<>();
                weatherInfo.put("temperature", liveData.get("temperature"));
                weatherInfo.put("weather", liveData.get("weather"));
                weatherInfo.put("windDirection", liveData.get("winddirection"));
                weatherInfo.put("windPower", liveData.get("windpower"));
                weatherInfo.put("humidity", liveData.get("humidity"));
                return weatherInfo;
            }
        }
        // 业务状态异常（status != 1）视为调用失败，让熔断器感知依赖不健康
        throw new IllegalStateException("高德天气 API 返回异常状态: " + (response != null ? response.get("status") : "null"));
    }

    /** 每次真实调用高德前先占一个配额；Redis 计数为主，本地计数兜底 */
    private boolean acquireQuota() {
        String today = LocalDate.now().toString();
        if (!today.equals(localQuotaDay)) {
            synchronized (this) {
                if (!today.equals(localQuotaDay)) {
                    localQuotaDay = today;
                    localDailyCount.set(0);
                }
            }
        }

        String quotaKey = "weather:quota:" + today;
        try {
            Long count = redisTemplate.opsForValue().increment(quotaKey);
            if (count != null) {
                if (count == 1) redisTemplate.expire(quotaKey, Duration.ofDays(2));
                return count <= weatherConfig.getDailyQuota();
            }
        } catch (Exception e) {
            log.debug("Redis 配额计数不可用，改用本地计数: {}", e.getMessage());
        }
        return localDailyCount.incrementAndGet() <= weatherConfig.getDailyQuota();
    }

    private String generateOutfitAdvice(String city, Map<String, Object> weatherData) {
        String weather = String.valueOf(weatherData.get("weather"));
        String temperature = String.valueOf(weatherData.get("temperature"));
        String windPower = String.valueOf(weatherData.get("windPower"));
        // 天气状况或温度变化时缓存键随之变化，避免拿到过期建议
        String cacheKey = "weather:outfit:" + city + ":" + weather + ":" + temperature + ":" + windPower;

        try {
            Object cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached instanceof String advice) return advice;
        } catch (Exception e) {
            log.debug("穿搭建议缓存读取失败，回源 DeepSeek: {}", e.getMessage());
        }

        try {
            String prompt = String.format(
                    "根据以下天气信息，给出简洁的穿衣建议（50字以内）：天气：%s，气温：%s℃，风力：%s",
                    weather, temperature, windPower
            );
            String advice = deepSeekService.chat(prompt);
            try {
                redisTemplate.opsForValue().set(cacheKey, advice, OUTFIT_TTL);
            } catch (Exception e) {
                log.debug("穿搭建议缓存写入失败: {}", e.getMessage());
            }
            return advice;
        } catch (Exception e) {
            log.error("生成穿搭建议失败: {}", e.getMessage());
            return "天气信息已获取，穿搭建议生成失败";
        }
    }
}