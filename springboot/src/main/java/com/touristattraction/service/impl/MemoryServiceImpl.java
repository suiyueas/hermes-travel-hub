package com.touristattraction.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.entity.UserMemory;
import com.touristattraction.entity.UserTravelProfile;
import com.touristattraction.mapper.UserMemoryMapper;
import com.touristattraction.mapper.UserTravelProfileMapper;
import com.touristattraction.service.MemoryService;
import com.touristattraction.system.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 记忆增强用户画像服务实现
 * 实现"记忆增强个性化（MAP）"系统
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MemoryServiceImpl implements MemoryService {

    private final UserMemoryMapper userMemoryMapper;
    private final UserTravelProfileMapper userTravelProfileMapper;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public void recordMemory(Long userId, String memoryType, String category,
                             Long entityId, String entityName, String memoryKey,
                             String memoryValue, String source) {
        // 检查是否已有相同记忆
        UserMemory existing = userMemoryMapper.selectByUserAndKey(userId, memoryKey);
        if (existing != null) {
            // 已有记忆，增强强度
            existing.setStrength(existing.getStrength() + 1);
            existing.setLastAccessedAt(LocalDateTime.now());
            // 更新记忆值（如果不同）
            if (memoryValue != null && !memoryValue.equals(existing.getMemoryValue())) {
                existing.setMemoryValue(memoryValue);
            }
            userMemoryMapper.update(existing);
            log.debug("增强已有记忆: userId={}, memoryKey={}, newStrength={}", userId, memoryKey, existing.getStrength());
        } else {
            // 创建新记忆
            UserMemory memory = new UserMemory();
            memory.setUserId(userId);
            memory.setMemoryType(memoryType);
            memory.setCategory(category);
            memory.setEntityId(entityId);
            memory.setEntityName(entityName);
            memory.setMemoryKey(memoryKey);
            memory.setMemoryValue(memoryValue);
            memory.setConfidence(0.8);
            memory.setSource(source);
            memory.setStrength(1);
            memory.setLastAccessedAt(LocalDateTime.now());
            userMemoryMapper.insert(memory);
            log.debug("创建新记忆: userId={}, memoryKey={}, type={}", userId, memoryKey, memoryType);
        }
    }

    @Override
    @Transactional
    public void deleteMemory(Long userId, Long memoryId) {
        UserMemory memory = userMemoryMapper.selectById(memoryId);
        if (memory == null) {
            throw new BusinessException(404, "记忆不存在");
        }
        if (!Objects.equals(memory.getUserId(), userId)) {
            throw new BusinessException(403, "无权删除他人记忆");
        }
        userMemoryMapper.deleteById(memoryId);
    }

    @Override
    public List<UserMemory> getUserMemories(Long userId) {
        return userMemoryMapper.selectByUserId(userId);
    }

    @Override
    public List<UserMemory> getUserMemoriesByCategory(Long userId, String category) {
        return userMemoryMapper.selectByUserAndCategory(userId, category);
    }

    @Override
    public List<UserMemory> getUserMemoriesByType(Long userId, String memoryType) {
        return userMemoryMapper.selectByUserAndType(userId, memoryType);
    }

    @Override
    public List<UserMemory> getTopMemories(Long userId, int limit) {
        return userMemoryMapper.selectTopByUserId(userId, limit);
    }

    @Override
    public UserTravelProfile getOrCreateProfile(Long userId) {
        UserTravelProfile profile = userTravelProfileMapper.selectByUserId(userId);
        if (profile == null) {
            profile = new UserTravelProfile();
            profile.setUserId(userId);
            profile.setPreferredBudgetLevel("medium");
            profile.setPreferredPace("moderate");
            profile.setTotalTrips(0);
            profile.setTotalDays(0);
            userTravelProfileMapper.insert(profile);
        }
        return profile;
    }

    @Override
    @Transactional
    public void recordTripCompletion(Long userId, int days, double dailySpend) {
        getOrCreateProfile(userId);
        userTravelProfileMapper.incrementTripStats(userId, days, dailySpend);
    }

    @Override
    public String generateRecommendationContext(Long userId) {
        try {
            // 1. 获取用户画像
            UserTravelProfile profile = getOrCreateProfile(userId);

            // 2. 获取用户Top记忆
            List<UserMemory> topMemories = getTopMemories(userId, 20);

            // 3. 构建上下文
            Map<String, Object> context = new HashMap<>();
            context.put("profile", profile);
            context.put("topMemories", topMemories.stream()
                    .collect(Collectors.groupingBy(
                            UserMemory::getCategory,
                            Collectors.mapping(UserMemory::getMemoryKey, Collectors.toList())
                    )));

            // 4. 提取偏好摘要
            Map<String, Object> summary = new HashMap<>();
            if (profile.getPreferredStyles() != null) {
                summary.put("styles", objectMapper.readValue(profile.getPreferredStyles(),
                        new TypeReference<List<String>>() {}));
            }
            if (profile.getPersonalityTags() != null) {
                summary.put("personality", objectMapper.readValue(profile.getPersonalityTags(),
                        new TypeReference<List<String>>() {}));
            }
            summary.put("budgetLevel", profile.getPreferredBudgetLevel());
            summary.put("pace", profile.getPreferredPace());
            summary.put("totalTrips", profile.getTotalTrips());
            context.put("summary", summary);

            return objectMapper.writeValueAsString(context);
        } catch (Exception e) {
            log.error("生成推荐上下文失败: userId={}", userId, e);
            return "{}";
        }
    }

}
