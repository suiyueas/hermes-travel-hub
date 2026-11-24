package com.touristattraction.service.search;

import java.util.List;

/**
 * 网络搜索服务接口
 * 提供实时网络搜索能力，用于增强AI回答的时效性
 */
public interface WebSearchService {

    /**
     * 执行网络搜索
     *
     * @param query 搜索查询
     * @param limit 返回结果数量
     * @return 搜索结果
     */
    WebSearchResult search(String query, int limit);

    /**
     * 搜索旅游相关信息
     * 自动优化查询词，添加旅游相关关键词
     *
     * @param query 用户查询
     * @param city 城市（可选）
     * @param limit 返回结果数量
     * @return 搜索结果
     */
    WebSearchResult searchTourism(String query, String city, int limit);

    /**
     * 检查搜索服务是否可用
     *
     * @return 是否可用
     */
    boolean isAvailable();
}
