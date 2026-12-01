package com.touristattraction.entity.dto;

import lombok.Data;

/**
 * 美食查询条件 DTO
 */
@Data
public class FoodQueryDTO {

    private String keyword;
    private String category;         // 分类筛选（川菜、粤菜等）
    private String city;
    private Long spotId;             // 按关联景点筛选
    private String sortBy;           // rating / quiet / newest
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private Integer offset;

    public void calculateOffset() {
        this.offset = (pageNum - 1) * pageSize;
    }
}
