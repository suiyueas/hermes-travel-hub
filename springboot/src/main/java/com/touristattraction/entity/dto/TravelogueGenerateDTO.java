package com.touristattraction.entity.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 游记生成请求
 */
@Data
public class TravelogueGenerateDTO {

    @NotEmpty(message = "请选择至少一个景点")
    private List<Long> spotIds;

    private List<String> images;   // 图片 URL 列表
    private String style;          // 文艺 / 幽默 / 攻略
    private Integer wordCount;     // 目标字数
}
