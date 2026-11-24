package com.touristattraction.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * AI导游人格化配置
 * 为AI导游赋予具有本地文化特色的虚拟形象
 */
@Data
public class AiPersona {

    private Long id;
    private String personaCode;        // 人格代码（如: hangzhou_hangxiaoyi, suzhou_tongtong）
    private String personaName;        // 人格名称（如: 杭小忆、苏通通）
    private String title;              // 称号（如: 杭州首席旅行官）
    private String avatarUrl;          // 头像URL
    private String personality;        // 性格描述（如: 活泼可爱、博学多才）
    private String speakingStyle;      // 说话风格（如: 喜欢用古诗词、爱讲冷笑话）
    private String expertise;          // 专长领域（如: 历史文化、美食探店）
    private String greeting;           // 默认问候语
    private String systemPrompt;       // 系统提示词
    private String catchphrase;        // 口头禅
    private String city;               // 关联城市
    private String cultureReference;   // 文化典故引用
    private Boolean isActive;          // 是否激活
    private Integer sortOrder;         // 排序序号

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
