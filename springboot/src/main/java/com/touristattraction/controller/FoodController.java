package com.touristattraction.controller;

import com.touristattraction.entity.dto.FoodQueryDTO;
import com.touristattraction.entity.vo.FoodVO;
import com.touristattraction.service.FoodService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 美食推荐控制器
 */
@RestController
@RequestMapping("/api/foods")
@RequiredArgsConstructor
public class FoodController {

    private final FoodService foodService;

    @GetMapping
    public Result<PageResult<FoodVO>> searchFoods(FoodQueryDTO query) {
        return Result.success(foodService.searchFoods(query));
    }

    @GetMapping("/{id}")
    public Result<FoodVO> getFoodById(@PathVariable Long id) {
        return Result.success(foodService.getFoodById(id));
    }

    @GetMapping("/city/{city}")
    public Result<List<FoodVO>> getFoodsByCity(@PathVariable String city,
                                                @RequestParam(defaultValue = "10") Integer limit) {
        return Result.success(foodService.getFoodsByCity(city, limit));
    }

    @GetMapping("/spot/{spotId}")
    public Result<List<FoodVO>> getFoodsBySpotId(@PathVariable Long spotId) {
        return Result.success(foodService.getFoodsBySpotId(spotId));
    }
}
