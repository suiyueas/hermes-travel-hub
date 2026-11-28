package com.touristattraction.service;

import com.touristattraction.entity.AiPersona;
import java.util.List;

/**
 * AI人格化服务
 * 为AI导游赋予具有本地文化特色的虚拟形象
 */
public interface AiPersonaService {

    /**
     * 获取所有激活的人格
     */
    List<AiPersona> getActivePersonas();

    /**
     * 根据城市获取人格
     */
    AiPersona getPersonaByCity(String city);

    /**
     * 根据代码获取人格
     */
    AiPersona getPersonaByCode(String personaCode);

    /**
     * 构建人格化系统提示词
     * @param basePrompt 基础提示词
     * @param persona 人格配置
     * @return 人格化后的提示词
     */
    String buildPersonaPrompt(String basePrompt, AiPersona persona);

    /**
     * 获取默认人格（通用旅行助手）
     */
    AiPersona getDefaultPersona();

    /** 获取用户选择的人格；未设置时返回 null（由调用方决定回退） */
    AiPersona getUserPersona(Long userId);

    /** 保存用户选择的人格（幂等 upsert） */
    AiPersona setUserPersona(Long userId, String personaCode);
}
