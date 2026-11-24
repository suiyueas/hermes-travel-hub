package com.touristattraction.service;

import com.touristattraction.entity.Expense;
import com.touristattraction.mapper.ExpenseMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class ExpenseService {

    private final ExpenseMapper expenseMapper;

    public ExpenseService(ExpenseMapper expenseMapper) {
        this.expenseMapper = expenseMapper;
    }

    public Expense addExpense(Expense expense) {
        expenseMapper.insert(expense);
        return expense;
    }

    public List<Expense> getExpensesByTrip(Long tripId) {
        return expenseMapper.selectByTripId(tripId);
    }

    public void deleteExpense(Long id) {
        expenseMapper.deleteById(id);
    }

    public List<Map<String, Object>> getSummary(Long tripId) {
        return expenseMapper.selectSummaryByTripId(tripId);
    }
}
