package com.touristattraction.entity.dto;

import lombok.Data;

/**
 * 结构化详细介绍中的一个分段（标题 + 正文）。
 * 三类内容共用，用户端与后台编辑器按数组顺序展示。
 */
@Data
public class DetailSection {

    private String title;
    private String body;

    public DetailSection() {
    }

    public DetailSection(String title, String body) {
        this.title = title;
        this.body = body;
    }
}
