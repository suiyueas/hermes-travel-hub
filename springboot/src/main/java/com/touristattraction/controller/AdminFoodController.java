package com.touristattraction.controller;

import com.touristattraction.entity.Food;
import com.touristattraction.entity.dto.FoodQueryDTO;
import com.touristattraction.entity.vo.FoodVO;
import com.touristattraction.mapper.FoodMapper;
import com.touristattraction.service.FoodService;
import com.touristattraction.service.RagService;
import com.touristattraction.service.ContentDetailService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 管理端 — 美食管理
 */
@RestController
@RequestMapping("/api/admin/foods")
@RequiredArgsConstructor
public class AdminFoodController {

    private final FoodMapper foodMapper;
    private final FoodService foodService;
    private final RagService ragService;
    private final ContentDetailService contentDetailService;

    @GetMapping
    public Result<PageResult<FoodVO>> listFoods(FoodQueryDTO query) {
        return Result.success(foodService.searchFoods(query));
    }

    @PostMapping
    public Result<Food> createFood(@RequestBody Food food) {
        foodMapper.insert(food);
        ragService.syncEntity("food", food.getId());
        return Result.success(food);
    }

    @PutMapping("/{id}")
    public Result<Food> updateFood(@PathVariable Long id, @RequestBody Food food) {
        food.setId(id);
        foodMapper.update(food);
        contentDetailService.evictCache("food", id);
        ragService.syncEntity("food", id);
        return Result.success(foodMapper.findById(id));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteFood(@PathVariable Long id) {
        foodMapper.deleteById(id);
        ragService.syncEntity("food", id);
        return Result.success();
    }
}
