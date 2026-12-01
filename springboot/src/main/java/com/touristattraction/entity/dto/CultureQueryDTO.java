package com.touristattraction.entity.dto;

import lombok.Data;

/**
 * 文化内容查询条件 DTO
 */
@Data
public class CultureQueryDTO {

    private String keyword;
    private String category;         // 非遗、民俗、历史故事、传统技艺、地方戏曲、传统节日、民间文学
    private String region;           // 地区筛选
    private String era;              // 年代筛选：古代/近代/现代
    private String status;           // 状态筛选：活态传承/濒危/已保护
    private String sort;             // 排序方式：latest/hottest/experience/favorites
    private String sortBy;           // 探索页排序：rating / quiet / newest（优先于 sort）
    private Long spotId;             // 按关联景点筛选
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private Integer offset;

    public void calculateOffset() {
        this.offset = (pageNum - 1) * pageSize;
    }
}
