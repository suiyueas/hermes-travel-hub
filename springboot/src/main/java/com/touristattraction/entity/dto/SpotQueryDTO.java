package com.touristattraction.entity.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 景点查询条件
 */
@Data
public class SpotQueryDTO {

    private String keyword;        // 名称/城市模糊搜索
    private String category;       // 分类筛选（自然风光、历史古迹等）
    private String province;
    private String city;
    private String tag;            // 标签
    private BigDecimal minRating;  // 最低评分
    private BigDecimal maxRating;
    private BigDecimal minPrice;   // 最低票价
    private BigDecimal maxPrice;
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private Integer offset;        // 分页偏移量（由 calculateOffset 计算）
    private String sortBy;         // rating / price / quiet / crowd
    private Integer maxCrowd;      // 预测拥挤指数上限（避人潮筛选）
    private BigDecimal userLng;    // 用户经度（按距离排序）
    private BigDecimal userLat;    // 用户纬度

    /**
     * 计算分页偏移量：offset = (pageNum - 1) * pageSize
     */
    public void calculateOffset() {
        this.offset = (this.pageNum - 1) * this.pageSize;
    }
}
