package com.touristattraction.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 收藏实体 — 对应 favorites 表
 */
@Data
public class Favorite {

    private Long id;
    private Long userId;
    private Long spotId;           // 兼容旧数据
    private String itemType;       // spot / food / culture
    private Long itemId;           // 收藏项目ID
    private String listName;       // 收藏夹名称，默认"默认"
    private String note;           // 备注
    private LocalDateTime createdAt;
}
