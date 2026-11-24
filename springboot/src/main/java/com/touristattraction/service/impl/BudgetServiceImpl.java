package com.touristattraction.service.impl;

import com.touristattraction.entity.dto.BudgetDTO;
import com.touristattraction.service.BudgetService;
import com.touristattraction.service.DeepSeekService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class BudgetServiceImpl implements BudgetService {

    private final DeepSeekService deepSeekService;

    @Override
    public Map<String, Object> optimizeBudget(BudgetDTO dto) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalBudget", dto.getTotalBudget());
        result.put("days", dto.getDays());

        try {
            String prompt = String.format(
                    "作为一个旅游预算规划专家，请为 %d 天的行程优化总预算 %s 元的分配。" +
                    "考虑以下因素：住宿、餐饮、交通、门票、购物等。" +
                    "请以JSON格式返回预算分配建议，包含每个类别的金额和占比。",
                    dto.getDays(), dto.getTotalBudget()
            );

            String aiResponse = deepSeekService.reasoning(prompt);
            result.put("aiAdvice", aiResponse);
            result.put("message", "AI 预算优化已完成");
        } catch (Exception e) {
            log.error("AI 预算优化失败: {}", e.getMessage());
            result.put("aiAdvice", null);
            result.put("message", "AI 预算优化服务暂时不可用");
        }

        return result;
    }
}