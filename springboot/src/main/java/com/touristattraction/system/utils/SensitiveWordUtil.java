package com.touristattraction.system.utils;

import java.util.List;

/**
 * 轻量敏感词过滤：命中即拒绝提交（评价场景）。
 * 词库后续可替换为 DFA / 词库表，此处保持与游记审核同口径。
 */
public final class SensitiveWordUtil {

    private static final List<String> WORDS = List.of(
            "赌博", "色情", "毒品", "诈骗", "传销", "暴力", "枪支", "代购",
            "刷单", "成人用品", "假证", "洗钱", "裸聊", "约炮", "一夜情", "代孕"
    );

    private SensitiveWordUtil() {}

    /** 返回命中的第一个敏感词，未命中返回 null */
    public static String firstMatch(String text) {
        if (text == null || text.isBlank()) return null;
        for (String word : WORDS) {
            if (text.contains(word)) return word;
        }
        return null;
    }

    public static boolean contains(String text) {
        return firstMatch(text) != null;
    }
}
