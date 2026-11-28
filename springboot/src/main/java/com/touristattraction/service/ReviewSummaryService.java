package com.touristattraction.service;

import com.touristattraction.entity.vo.ReviewSummaryVO;

/**
 * "大家说" 点评摘要服务。
 */
public interface ReviewSummaryService {

    /** 获取摘要（带 Redis 5 分钟缓存，缓存不可用时自动降级） */
    ReviewSummaryVO getSummary(String contentType, Long contentId);

    /** 新点评审核通过后异步刷新摘要 */
    void refreshAsync(String contentType, Long contentId);
}
