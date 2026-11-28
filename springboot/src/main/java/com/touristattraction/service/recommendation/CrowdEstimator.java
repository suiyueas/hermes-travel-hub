package com.touristattraction.service.recommendation;

import java.time.LocalDate;

/**
 * 预测拥挤指数估算工具。
 *
 * 指数来自「近期活动量 × 节假日/暑期/周末系数」，仅用于筛选与推荐排序的参考，
 * 不是实时人流数据，也不声称具备位置轨迹能力。
 */
public final class CrowdEstimator {

    private CrowdEstimator() {}

    /** @param activityCount 近 30 天点评/游记等活动量 */
    public static int estimate(int activityCount, LocalDate date) {
        int index = Math.min(100, Math.max(0, activityCount) * 6);
        return isPeakPeriod(date) ? Math.min(100, (int) Math.round(index * 1.35)) : index;
    }

    public static String label(int index) {
        return index < 30 ? "舒适" : index < 60 ? "适中" : "较拥挤";
    }

    /** 节假日 / 暑期 / 周末规则（估算用，不含精确调休表）。 */
    public static boolean isPeakPeriod(LocalDate date) {
        int month = date.getMonthValue();
        int day = date.getDayOfMonth();
        if (date.getDayOfWeek().getValue() >= 6) return true;
        if (month == 1 && day <= 3) return true;
        if (month == 2 && day >= 10 && day <= 17) return true;
        if (month == 4 && day >= 4 && day <= 6) return true;
        if (month == 5 && day <= 5) return true;
        if (month == 6 && day >= 8 && day <= 10) return true;
        if (month == 10 && day <= 7) return true;
        return month == 7 || month == 8;
    }
}
