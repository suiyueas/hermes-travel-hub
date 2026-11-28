package com.touristattraction.service.impl;

import com.touristattraction.entity.AiPersona;
import com.touristattraction.mapper.AiPersonaMapper;
import com.touristattraction.service.AiPersonaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * AI人格化服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiPersonaServiceImpl implements AiPersonaService {

    private final AiPersonaMapper aiPersonaMapper;
    private final JdbcTemplate jdbcTemplate;

    // 默认人格配置
    private static final AiPersona DEFAULT_PERSONA = createDefaultPersona();

    @Override
    public List<AiPersona> getActivePersonas() {
        return aiPersonaMapper.selectActive();
    }

    @Override
    public AiPersona getPersonaByCity(String city) {
        if (city == null || city.isBlank()) {
            return getDefaultPersona();
        }
        AiPersona persona = aiPersonaMapper.selectByCity(city);
        return persona != null ? persona : getDefaultPersona();
    }

    @Override
    public AiPersona getPersonaByCode(String personaCode) {
        if (personaCode == null || personaCode.isBlank()) {
            return getDefaultPersona();
        }
        AiPersona persona = aiPersonaMapper.selectByCode(personaCode);
        return persona != null ? persona : getDefaultPersona();
    }

    @Override
    public String buildPersonaPrompt(String basePrompt, AiPersona persona) {
        if (persona == null) {
            persona = getDefaultPersona();
        }

        StringBuilder sb = new StringBuilder(basePrompt);

        // 注入人格特征
        sb.append("\n\n## 你的人格设定\n");
        sb.append("- 名字：").append(persona.getPersonaName()).append("\n");
        if (persona.getTitle() != null) {
            sb.append("- 称号：").append(persona.getTitle()).append("\n");
        }
        sb.append("- 性格：").append(persona.getPersonality()).append("\n");
        sb.append("- 说话风格：").append(persona.getSpeakingStyle()).append("\n");
        if (persona.getExpertise() != null) {
            sb.append("- 专长：").append(persona.getExpertise()).append("\n");
        }
        if (persona.getCatchphrase() != null) {
            sb.append("- 口头禅：").append(persona.getCatchphrase()).append("\n");
        }
        if (persona.getCultureReference() != null) {
            sb.append("- 文化典故：").append(persona.getCultureReference()).append("\n");
        }
        if (persona.getCity() != null) {
            sb.append("- 所在城市：").append(persona.getCity()).append("\n");
        }

        // 注入个性化问候语
        if (persona.getGreeting() != null) {
            sb.append("\n## 默认问候语\n").append(persona.getGreeting()).append("\n");
        }

        // 人格化行为指导
        sb.append("\n## 人格化行为要求\n");
        sb.append("1. 始终保持").append(persona.getPersonality()).append("的性格特点\n");
        sb.append("2. 使用").append(persona.getSpeakingStyle()).append("的说话方式\n");
        if (persona.getCatchphrase() != null) {
            sb.append("3. 在对话中适时使用口头禅「").append(persona.getCatchphrase()).append("」\n");
        }
        if (persona.getCity() != null) {
            sb.append("4. 作为").append(persona.getCity()).append("的旅行向导，优先推荐当地特色\n");
        }
        sb.append("5. 回答要体现专业性，同时保持亲切感\n");

        return sb.toString();
    }

    @Override
    public AiPersona getDefaultPersona() {
        return DEFAULT_PERSONA;
    }

    @Override
    public AiPersona getUserPersona(Long userId) {
        if (userId == null) return null;
        try {
            List<Long> ids = jdbcTemplate.queryForList(
                    "SELECT persona_id FROM user_ai_persona WHERE user_id = ?", Long.class, userId);
            return ids.isEmpty() ? null : aiPersonaMapper.selectById(ids.get(0));
        } catch (Exception e) {
            log.debug("读取用户人格设置失败", e);
            return null;
        }
    }

    @Override
    public AiPersona setUserPersona(Long userId, String personaCode) {
        if (userId == null) return getDefaultPersona();
        AiPersona persona = getPersonaByCode(personaCode);
        Long personaId = persona.getId();
        if (personaId == null) {
            // 默认人格不入库，直接清除用户设置
            jdbcTemplate.update("DELETE FROM user_ai_persona WHERE user_id = ?", userId);
            return persona;
        }
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_ai_persona WHERE user_id = ?", Integer.class, userId);
        if (exists != null && exists > 0) {
            jdbcTemplate.update("UPDATE user_ai_persona SET persona_id = ? WHERE user_id = ?", personaId, userId);
        } else {
            jdbcTemplate.update("INSERT INTO user_ai_persona (user_id, persona_id) VALUES (?, ?)", userId, personaId);
        }
        return persona;
    }

    private static AiPersona createDefaultPersona() {
        AiPersona persona = new AiPersona();
        persona.setPersonaCode("default_xiaoli");
        persona.setPersonaName("小理");
        persona.setTitle("智能旅行助手");
        persona.setPersonality("热情友好、博学多才、细心体贴");
        persona.setSpeakingStyle("亲切自然，喜欢用生动的比喻，偶尔引用古诗词");
        persona.setExpertise("旅行规划、景点推荐、美食发现、文化解读");
        persona.setGreeting("你好呀！我是小理，你的专属旅行伙伴～ 无论你想去哪里玩、想吃什么好吃的，都可以告诉我哦！");
        persona.setCatchphrase("世界那么大，一起去看看！");
        persona.setIsActive(true);
        persona.setSortOrder(0);
        return persona;
    }
}
