package com.touristattraction.entity.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * "大家说" 点评摘要：由已审核点评归纳出的要点 + 代表性引用。
 */
@Data
public class ReviewSummaryVO {

    private String contentType;
    private Long contentId;
    private Integer reviewCount;
    private BigDecimal averageRating;
    private List<Highlight> highlights = new ArrayList<>();
    private LocalDateTime generatedAt;

    @Data
    public static class Highlight {
        /** 归纳出的要点，如「风景优美」 */
        private String text;
        /** 代表性原话（截断到 100 字以内） */
        private String quote;
        /** 来源点评 ID，前端可跳转到对应点评 */
        private Long reviewId;
        private String username;
        private Integer rating;
    }
}
