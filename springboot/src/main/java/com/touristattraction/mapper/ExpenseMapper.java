package com.touristattraction.mapper;

import com.touristattraction.entity.Expense;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface ExpenseMapper {

    int insert(Expense expense);

    List<Expense> selectByTripId(@Param("tripId") Long tripId);

    int deleteById(@Param("id") Long id);

    List<Map<String, Object>> selectSummaryByTripId(@Param("tripId") Long tripId);
}
