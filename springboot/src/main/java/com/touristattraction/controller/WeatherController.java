package com.touristattraction.controller;

import com.touristattraction.service.WeatherService;
import com.touristattraction.system.domain.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 天气控制器
 */
@RestController
@RequestMapping("/api/weather")
@RequiredArgsConstructor
public class WeatherController {

    private final WeatherService weatherService;

    @GetMapping("/spot/{id}")
    public Result<Map<String, Object>> getWeatherBySpotId(@PathVariable Long id) {
        return Result.success(weatherService.getWeatherBySpotId(id));
    }
}
