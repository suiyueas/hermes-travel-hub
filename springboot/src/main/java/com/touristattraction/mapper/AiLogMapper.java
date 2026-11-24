package com.touristattraction.mapper;

import com.touristattraction.entity.AiLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * AI 日志 Mapper — 对应 ai_logs 表
 */
@Mapper
public interface AiLogMapper {

    List<AiLog> findAll(@Param("offset") Integer offset, @Param("limit") Integer limit);

    List<AiLog> findByFailed();

    int insert(AiLog aiLog);

    long count();
}
