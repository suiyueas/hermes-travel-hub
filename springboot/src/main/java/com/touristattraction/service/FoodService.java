package com.touristattraction.service;

import com.touristattraction.entity.dto.FoodQueryDTO;
import com.touristattraction.entity.vo.FoodVO;
import com.touristattraction.system.domain.PageResult;

import java.util.List;

/**
 * 美食服务接口
 */
public interface FoodService {

    FoodVO getFoodById(Long id);

    PageResult<FoodVO> searchFoods(FoodQueryDTO query);

    List<FoodVO> getFoodsByCity(String city, Integer limit);

    List<FoodVO> getFoodsBySpotId(Long spotId);
}
