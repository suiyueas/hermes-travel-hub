package com.touristattraction.entity.vo;

import lombok.Data;

/**
 * 搜索联想建议VO
 */
@Data
public class SearchSuggestionVO {
    
    /**
     * 建议文本
     */
    private String text;
    
    /**
     * 类型：spot/food/culture/travelogue
     */
    private String type;
    
    /**
     * 类型中文名
     */
    private String typeName;
    
    /**
     * 关联ID
     */
    private Long id;
    
    /**
     * 额外信息（如城市、评分等）
     */
    private String extra;
}
