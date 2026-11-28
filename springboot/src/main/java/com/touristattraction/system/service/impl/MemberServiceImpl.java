package com.touristattraction.system.service.impl;

import com.touristattraction.system.domain.*;
import com.touristattraction.system.exception.BusinessException;
import com.touristattraction.system.mapper.*;
import com.touristattraction.system.service.MemberService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 会员服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

    private final UserMapper userMapper;
    private final MemberLevelMapper memberLevelMapper;
    private final MemberBenefitMapper memberBenefitMapper;
    private final LevelBenefitMapper levelBenefitMapper;
    private final UserPointsLogMapper userPointsLogMapper;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public Map<String, Object> getUserMemberInfo(Long userId) {
        User user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        // 获取当前等级信息
        MemberLevel currentLevel = memberLevelMapper.findById(user.getMemberLevelId() != null ? user.getMemberLevelId() : 1L);
        if (currentLevel == null) {
            currentLevel = memberLevelMapper.findByCode("NORMAL");
        }

        // 获取下一等级信息
        List<MemberLevel> allLevels = memberLevelMapper.findActive();
        MemberLevel nextLevel = null;
        for (MemberLevel level : allLevels) {
            if (level.getLevelOrder() > currentLevel.getLevelOrder()) {
                nextLevel = level;
                break;
            }
        }

        // 计算积分进度
        int currentPoints = user.getMemberPoints() != null ? user.getMemberPoints() : 0;
        int nextLevelPoints = nextLevel != null ? nextLevel.getMinPoints() : currentLevel.getMinPoints();
        int progress = nextLevelPoints > 0 ? Math.min(100, (currentPoints * 100) / nextLevelPoints) : 100;

        Map<String, Object> result = new HashMap<>();
        result.put("userId", userId);
        result.put("username", user.getUsername());
        result.put("currentPoints", currentPoints);
        result.put("currentLevel", currentLevel);
        result.put("nextLevel", nextLevel);
        result.put("progress", progress);
        result.put("pointsToNextLevel", nextLevel != null ? Math.max(0, nextLevel.getMinPoints() - currentPoints) : 0);

        return result;
    }

    @Override
    public List<MemberLevel> getMemberLevels() {
        return memberLevelMapper.findActive();
    }

    @Override
    public MemberLevel getMemberLevelById(Long id) {
        return memberLevelMapper.findById(id);
    }

    @Override
    public MemberLevel getMemberLevelByCode(String code) {
        return memberLevelMapper.findByCode(code);
    }

    @Override
    @Transactional
    public void updateMemberLevel(MemberLevel memberLevel) {
        if (memberLevel.getId() == null) {
            throw new BusinessException(400, "等级ID不能为空");
        }
        memberLevelMapper.update(memberLevel);
    }

    @Override
    public List<MemberBenefit> getMemberBenefits() {
        return memberBenefitMapper.findActive();
    }

    @Override
    public MemberBenefit getMemberBenefitById(Long id) {
        return memberBenefitMapper.findById(id);
    }

    @Override
    @Transactional
    public void updateMemberBenefit(MemberBenefit memberBenefit) {
        if (memberBenefit.getId() == null) {
            throw new BusinessException(400, "权益ID不能为空");
        }
        memberBenefitMapper.update(memberBenefit);
    }

    @Override
    public List<Map<String, Object>> getUserBenefits(Long userId) {
        User user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        Long levelId = user.getMemberLevelId() != null ? user.getMemberLevelId() : 1L;
        List<LevelBenefit> levelBenefits = levelBenefitMapper.findByLevelIdWithDetails(levelId);

        return levelBenefits.stream().map(lb -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", lb.getId());
            map.put("benefitId", lb.getBenefitId());
            map.put("benefitLimit", lb.getBenefitLimit());
            map.put("benefitValue", lb.getBenefitValue());
            if (lb.getMemberBenefit() != null) {
                map.put("benefitCode", lb.getMemberBenefit().getBenefitCode());
                map.put("benefitName", lb.getMemberBenefit().getBenefitName());
                map.put("benefitType", lb.getMemberBenefit().getBenefitType());
                map.put("description", lb.getMemberBenefit().getDescription());
                map.put("icon", lb.getMemberBenefit().getIcon());
            }
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void addPoints(Long userId, Integer points, String sourceType, String sourceId, String description) {
        User user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        // 获取当前等级的积分倍率
        Long levelId = user.getMemberLevelId() != null ? user.getMemberLevelId() : 1L;
        MemberLevel level = memberLevelMapper.findById(levelId);
        double multiplier = level != null && level.getPointMultiplier() != null ? level.getPointMultiplier().doubleValue() : 1.0;

        // 计算实际积分（应用倍率）
        int actualPoints = (int) Math.round(points * multiplier);

        // 记录积分日志
        UserPointsLog pointsLog = new UserPointsLog();
        pointsLog.setUserId(userId);
        pointsLog.setPoints(actualPoints);
        pointsLog.setSourceType(sourceType);
        pointsLog.setSourceId(sourceId);
        pointsLog.setDescription(description);
        userPointsLogMapper.insert(pointsLog);

        // 更新用户积分
        int currentPoints = user.getMemberPoints() != null ? user.getMemberPoints() : 0;
        user.setMemberPoints(currentPoints + actualPoints);
        userMapper.update(user);

        log.info("用户{}获得{}积分(原始{}，倍率{})，来源：{}", 
            userId, actualPoints, points, multiplier, sourceType);

        // 检查是否可以升级
        checkAndUpgrade(userId);
    }

    @Override
    @Transactional
    public boolean awardTaskOnce(Long userId, Integer points, String sourceId, String description) {
        if (sourceId == null || sourceId.isBlank()) return false;
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_points_log WHERE user_id = ? AND source_type = 'TASK' AND source_id = ?",
                Integer.class, userId, sourceId);
        if (exists != null && exists > 0) return false;
        addPoints(userId, points, "TASK", sourceId, description);
        return true;
    }

    @Override
    @Transactional
    public boolean checkAndUpgrade(Long userId) {
        User user = userMapper.findById(userId);
        if (user == null) {
            return false;
        }

        int currentPoints = user.getMemberPoints() != null ? user.getMemberPoints() : 0;
        Long currentLevelId = user.getMemberLevelId() != null ? user.getMemberLevelId() : 1L;
        MemberLevel currentLevel = memberLevelMapper.findById(currentLevelId);

        if (currentLevel == null) {
            return false;
        }

        // 查找应该达到的最高等级
        List<MemberLevel> allLevels = memberLevelMapper.findActive();
        MemberLevel targetLevel = currentLevel;

        for (MemberLevel level : allLevels) {
            if (currentPoints >= level.getMinPoints() && level.getLevelOrder() > targetLevel.getLevelOrder()) {
                targetLevel = level;
            }
        }

        // 如果需要升级
        if (targetLevel.getLevelOrder() > currentLevel.getLevelOrder()) {
            user.setMemberLevelId(targetLevel.getId() != null ? targetLevel.getId().intValue() : 1);
            // 兼容旧的memberLevel字段
            if (targetLevel.getLevelOrder() >= 1) {
                user.setMemberLevel(1);
            }
            userMapper.update(user);
            log.info("用户{}从{}升级到{}", userId, currentLevel.getLevelName(), targetLevel.getLevelName());
            return true;
        }

        return false;
    }

    @Override
    public List<UserPointsLog> getUserPointsLog(Long userId, int pageNum, int pageSize) {
        int offset = (pageNum - 1) * pageSize;
        return userPointsLogMapper.findByUserIdWithPaging(userId, offset, pageSize);
    }

    @Override
    public int getUserPointsLogCount(Long userId) {
        return userPointsLogMapper.countByUserId(userId);
    }

    @Override
    public Map<String, Object> getMemberDashboard() {
        Map<String, Object> dashboard = new HashMap<>();

        // 总会员数
        List<User> allUsers = userMapper.findAll();
        dashboard.put("totalMembers", allUsers.size());

        // 各等级会员数
        Map<Integer, Long> levelDistribution = allUsers.stream()
            .collect(Collectors.groupingBy(
                u -> Integer.valueOf(u.getMemberLevelId() != null ? u.getMemberLevelId() : 1),
                Collectors.counting()
            ));
        dashboard.put("levelDistribution", levelDistribution);

        // 付费会员数（非普通会员）
        long paidMembers = allUsers.stream()
            .filter(u -> u.getMemberLevelId() != null && u.getMemberLevelId() > 1)
            .count();
        dashboard.put("paidMembers", paidMembers);

        // 积分统计
        int totalPoints = allUsers.stream()
            .mapToInt(u -> u.getMemberPoints() != null ? u.getMemberPoints() : 0)
            .sum();
        dashboard.put("totalPoints", totalPoints);

        return dashboard;
    }

    @Override
    public List<Map<String, Object>> getLevelBenefits(Long levelId) {
        List<LevelBenefit> levelBenefits = levelBenefitMapper.findByLevelIdWithDetails(levelId);
        return levelBenefits.stream().map(lb -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", lb.getId());
            map.put("levelId", lb.getLevelId());
            map.put("benefitId", lb.getBenefitId());
            map.put("benefitLimit", lb.getBenefitLimit());
            map.put("benefitValue", lb.getBenefitValue());
            if (lb.getMemberBenefit() != null) {
                map.put("benefitName", lb.getMemberBenefit().getBenefitName());
                map.put("benefitType", lb.getMemberBenefit().getBenefitType());
                map.put("icon", lb.getMemberBenefit().getIcon());
            }
            return map;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void updateLevelBenefits(Long levelId, List<Map<String, Object>> benefits) {
        // 删除原有配置
        levelBenefitMapper.deleteByLevelId(levelId);

        // 插入新配置
        for (Map<String, Object> benefit : benefits) {
            LevelBenefit lb = new LevelBenefit();
            lb.setLevelId(levelId);
            lb.setBenefitId(Long.valueOf(benefit.get("benefitId").toString()));
            lb.setBenefitLimit(benefit.get("benefitLimit") != null ? Integer.valueOf(benefit.get("benefitLimit").toString()) : -1);
            lb.setBenefitValue(benefit.get("benefitValue") != null ? benefit.get("benefitValue").toString() : null);
            levelBenefitMapper.insert(lb);
        }
    }
}
