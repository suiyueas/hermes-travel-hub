package com.touristattraction.entity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 回复评价请求
 */
@Data
public class ReviewReplyDTO {

    @NotNull(message = "评价ID不能为空")
    private Long reviewId;

    @NotBlank(message = "回复内容不能为空")
    @Size(min = 2, max = 500, message = "回复内容长度2-500字")
    private String content;
}
