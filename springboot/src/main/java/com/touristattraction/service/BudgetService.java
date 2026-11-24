package com.touristattraction.service;

import com.touristattraction.entity.dto.BudgetDTO;

import java.util.Map;

/**
 * 预算服务接口
 */
public interface BudgetService {

    /**
     * AI 预算分配
     */
    Map<String, Object> optimizeBudget(BudgetDTO dto);
}
