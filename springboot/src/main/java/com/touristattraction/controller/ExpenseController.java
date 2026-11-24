package com.touristattraction.controller;

import com.touristattraction.entity.Expense;
import com.touristattraction.service.ExpenseService;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.SecurityUtil;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    /**
     * 添加消费记录
     */
    @PostMapping("/trips/{tripId}/expenses")
    public Result<Expense> addExpense(@PathVariable Long tripId, @RequestBody Expense expense) {
        Long userId = SecurityUtil.getCurrentUserId();
        expense.setTripId(tripId);
        expense.setUserId(userId);
        expenseService.addExpense(expense);
        return Result.success(expense);
    }

    /**
     * 获取行程消费列表
     */
    @GetMapping("/trips/{tripId}/expenses")
    public Result<List<Expense>> getExpenses(@PathVariable Long tripId) {
        List<Expense> expenses = expenseService.getExpensesByTrip(tripId);
        return Result.success(expenses);
    }

    /**
     * 获取行程消费汇总
     */
    @GetMapping("/trips/{tripId}/expenses/summary")
    public Result<List<Map<String, Object>>> getSummary(@PathVariable Long tripId) {
        List<Map<String, Object>> summary = expenseService.getSummary(tripId);
        return Result.success(summary);
    }

    /**
     * 删除消费记录
     */
    @DeleteMapping("/expenses/{id}")
    public Result<Void> deleteExpense(@PathVariable Long id) {
        expenseService.deleteExpense(id);
        return Result.success();
    }
}
