package com.touristattraction.service.impl;

import com.touristattraction.entity.Spot;
import com.touristattraction.mapper.SpotMapper;
import com.touristattraction.service.DeepSeekService;
import com.touristattraction.service.WeatherService;
import com.touristattraction.system.config.WeatherConfig;
import com.touristattraction.system.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
                String outfitAdvice = generateOutfitAdvice(weatherData);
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
                    return weatherInfo;
                }
            }
        } catch (Exception e) {
            log.error("调用高德天气 API 失败: {}", e.getMessage());
        }
        return null;
    }

    private String generateOutfitAdvice(Map<String, Object> weatherData) {
        try {
            String weather = (String) weatherData.get("weather");
            String temperature = (String) weatherData.get("temperature");
            String windPower = (String) weatherData.get("windPower");

            String prompt = String.format(
                    "根据以下天气信息，给出简洁的穿衣建议（50字以内）：天气：%s，气温：%s℃，风力：%s",
                    weather, temperature, windPower
            );

            return deepSeekService.chat(prompt);
        } catch (Exception e) {
            log.error("生成穿搭建议失败: {}", e.getMessage());
            return "天气信息已获取，穿搭建议生成失败";
        }
    }
}