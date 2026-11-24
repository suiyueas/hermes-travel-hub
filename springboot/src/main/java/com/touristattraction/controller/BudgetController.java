package com.touristattraction.controller;

import com.touristattraction.entity.dto.BudgetDTO;
import com.touristattraction.service.BudgetService;
import com.touristattraction.system.domain.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 预算控制器
 */
@RestController
@RequestMapping("/api/budget")
@RequiredArgsConstructor
public class BudgetController {

    private final BudgetService budgetService;

    @PostMapping("/optimize")
    public Result<Map<String, Object>> optimizeBudget(@Valid @RequestBody BudgetDTO dto) {
        return Result.success(budgetService.optimizeBudget(dto));
    }
}
