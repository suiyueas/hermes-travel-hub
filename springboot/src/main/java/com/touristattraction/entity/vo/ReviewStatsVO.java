package com.touristattraction.entity.vo;

import lombok.Data;

/**
 * 评价统计VO
 */
@Data
public class ReviewStatsVO {

    private Long totalCount;       // 总评价数
    private Long todayCount;       // 今日新增
    private Long pendingCount;     // 待审核数
    private Double avgRating;      // 平均评分
    private Double imageRate;      // 有图率（百分比）

    // 评分分布
    private Long rating5Count;
    private Long rating4Count;
    private Long rating3Count;
    private Long rating2Count;
    private Long rating1Count;
}
