package com.touristattraction.mapper;

import com.touristattraction.entity.SearchKeyword;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 搜索同义词 Mapper — 对应 search_keywords 表
 */
@Mapper
public interface SearchKeywordMapper {

    /**
     * 查询所有同义词记录
     */
    List<SearchKeyword> findAll();
}
