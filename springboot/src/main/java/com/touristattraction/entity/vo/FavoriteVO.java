package com.touristattraction.entity.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 收藏详情响应（含景点/美食/文化信息）
 */
@Data
public class FavoriteVO {

    private Long id;
    private Long userId;
    private Long spotId;
    private String itemType;       // spot / food / culture
    private Long itemId;
    private String listName;
    private String note;
    private LocalDateTime createdAt;

    // 通用信息字段（根据 itemType 填充）
    private String itemName;       // 景点名/美食名/文化标题
    private String itemLocation;   // 省份+城市 / 城市 / 分类
    private String itemImages;     // MyBatis 读取为 JSON 字符串，Service 中解析为 List
    private List<String> itemImageList;  // 解析后的图片数组，返回给前端

    // 景点专用字段（保持向后兼容）
    private String spotName;
    private String spotProvince;
    private String spotCity;
    private String spotImages;     // MyBatis 读取为 JSON 字符串，Service 中解析为 List
    private List<String> spotImageList;  // 解析后的图片数组，返回给前端
    private Double spotRating;
}
