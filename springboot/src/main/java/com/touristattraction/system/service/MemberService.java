package com.touristattraction.system.service;

import com.touristattraction.system.domain.MemberBenefit;
import com.touristattraction.system.domain.MemberLevel;
import com.touristattraction.system.domain.UserPointsLog;

import java.util.List;
import java.util.Map;

/**
 * 会员服务接口
 */
public interface MemberService {

    /**
     * 获取用户会员信息
     */
    Map<String, Object> getUserMemberInfo(Long userId);

    /**
     * 获取所有等级配置
     */
    List<MemberLevel> getMemberLevels();

    /**
     * 根据ID获取等级
     */
    MemberLevel getMemberLevelById(Long id);

    /**
     * 根据代码获取等级
     */
    MemberLevel getMemberLevelByCode(String code);

    /**
     * 更新等级配置
     */
    void updateMemberLevel(MemberLevel memberLevel);

    /**
     * 获取所有权益配置
     */
    List<MemberBenefit> getMemberBenefits();

    /**
     * 根据ID获取权益
     */
    MemberBenefit getMemberBenefitById(Long id);

    /**
     * 更新权益配置
     */
    void updateMemberBenefit(MemberBenefit memberBenefit);

    /**
     * 获取用户可用权益列表
     */
    List<Map<String, Object>> getUserBenefits(Long userId);

    /**
     * 添加积分
     */
    void addPoints(Long userId, Integer points, String sourceType, String sourceId, String description);

    /**
     * 任务积分（幂等）：同一业务来源只发放一次。
     *
     * @return true 表示本次实际发放，false 表示之前已发放过
     */
    boolean awardTaskOnce(Long userId, Integer points, String sourceId, String description);

    /**
     * 检查并升级用户等级
     */
    boolean checkAndUpgrade(Long userId);

    /**
     * 获取用户积分日志
     */
    List<UserPointsLog> getUserPointsLog(Long userId, int pageNum, int pageSize);

    /**
     * 获取用户积分日志总数
     */
    int getUserPointsLogCount(Long userId);

    /**
     * 获取会员数据看板
     */
    Map<String, Object> getMemberDashboard();

    /**
     * 获取等级权益配置
     */
    List<Map<String, Object>> getLevelBenefits(Long levelId);

    /**
     * 更新等级权益配置
     */
    void updateLevelBenefits(Long levelId, List<Map<String, Object>> benefits);
}
