package com.touristattraction.service.impl;

import com.touristattraction.entity.Spot;
import com.touristattraction.mapper.SpotMapper;
import com.touristattraction.service.DeepSeekService;
import com.touristattraction.service.WeatherService;
import com.touristattraction.system.config.WeatherConfig;
import com.touristattraction.system.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class WeatherServiceImpl implements WeatherService {

    private final SpotMapper spotMapper;
    private final WeatherConfig weatherConfig;
    private final DeepSeekService deepSeekService;
    private final RedisTemplate<String, Object> redisTemplate;

    /** 天气数据变化较慢，按城市缓存 10 分钟，显著降低高德天气 API 调用量 */
    private static final Duration WEATHER_TTL = Duration.ofMinutes(10);
    /** 穿搭建议依赖 DeepSeek（付费），按城市+天气状况缓存 1 小时 */
    private static final Duration OUTFIT_TTL = Duration.ofHours(1);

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
        try {
            Object cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached instanceof Map<?, ?> map) {
                Map<String, Object> hit = new LinkedHashMap<>();
                for (Map.Entry<?, ?> e : map.entrySet()) {
                    hit.put(String.valueOf(e.getKey()), e.getValue());
                }
                return hit;
            }
        } catch (Exception e) {
            log.debug("天气缓存读取失败，回源高德 API: {}", e.getMessage());
        }

        try {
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
                    try {
                        redisTemplate.opsForValue().set(cacheKey, weatherInfo, WEATHER_TTL);
                    } catch (Exception e) {
                        log.debug("天气缓存写入失败: {}", e.getMessage());
                    }
                    return weatherInfo;
                }
            }
        } catch (Exception e) {
            log.error("调用高德天气 API 失败: {}", e.getMessage());
        }
        return null;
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