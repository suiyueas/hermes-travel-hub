package com.touristattraction.entity.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发表评价请求
 */
@Data
public class ReviewDTO {

    // spotId 由路径变量注入，不需要 @NotNull 验证
    private Long spotId;

    /** 内容类型：spot / food / culture */
    private String contentType;

    /** 通用内容ID */
    private Long contentId;

    @NotNull(message = "评分不能为空")
    @Min(value = 1, message = "评分最低 1 星")
    @Max(value = 5, message = "评分最高 5 星")
    private Integer rating;

    private String title;  // 评价标题（可选）

    @NotBlank(message = "评价内容不能为空")
    @Size(min = 10, message = "评价内容至少10个字")
    private String content;

    private String images;  // 图片 JSON 数组，最多9张

    private Boolean isAnonymous;  // 是否匿名点评
}
