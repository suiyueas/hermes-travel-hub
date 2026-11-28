package com.touristattraction.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 心愿单收藏夹（favorites.list_name 的元数据）
 */
@Data
public class FavoriteFolder {

    private Long id;
    private Long userId;
    private String name;
    private String description;
    private Integer sortOrder;
    /** public / friends / private */
    private String visibility;
    private String shareToken;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
