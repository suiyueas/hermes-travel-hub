package com.touristattraction.system.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "weather")
public class WeatherConfig {
    private String apiKey;
    private String baseUrl;
    /** 每日最多调用高德天气 API 的次数，硬上限，防止超额 */
    private int dailyQuota = 3000;
    /** 本地一级缓存分钟数（Redis 故障时的兜底） */
    private int localCacheMinutes = 5;
}