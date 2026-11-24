package com.touristattraction.service;

import java.util.Map;

/**
 * 天气服务接口
 */
public interface WeatherService {

    /**
     * 获取景点天气 + 穿搭建议
     */
    Map<String, Object> getWeatherBySpotId(Long spotId);
}
