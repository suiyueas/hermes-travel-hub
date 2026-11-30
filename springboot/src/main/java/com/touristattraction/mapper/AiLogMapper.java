package com.touristattraction.mapper;

import com.touristattraction.entity.AiLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * AI 日志 Mapper — 对应 ai_logs 表
 */
@Mapper
public interface AiLogMapper {

    List<AiLog> findAll(@Param("offset") Integer offset, @Param("limit") Integer limit);

    List<AiLog> findByFailed();

    int insert(AiLog aiLog);

    long count();

    /** 近 7 天每日 AI 调用量（看板趋势图） */
    @Select("SELECT DATE_FORMAT(created_at, '%m-%d') AS day, COUNT(*) AS count " +
            "FROM ai_logs WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY) " +
            "GROUP BY DATE_FORMAT(created_at, '%m-%d') ORDER BY DATE_FORMAT(created_at, '%m-%d')")
    List<Map<String, Object>> countByDayLast7();

    /** 今日 AI 调用量 */
    @Select("SELECT COUNT(*) FROM ai_logs WHERE created_at >= CURDATE()")
    long countToday();
}
