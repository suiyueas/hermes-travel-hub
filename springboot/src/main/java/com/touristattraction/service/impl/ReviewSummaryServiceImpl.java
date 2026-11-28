package com.touristattraction.service.impl;

import com.touristattraction.entity.Review;
import com.touristattraction.entity.vo.ReviewSummaryVO;
import com.touristattraction.mapper.ReviewMapper;
import com.touristattraction.service.ReviewSummaryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 基于已审核点评的轻量摘要。
 *
 * 采用规则归纳而非直接调用大模型：无外部 API 成本、结果稳定可复现，
 * 每条要点都带来源点评 ID 与原文引用，便于在论文中说明"可解释、不编造"。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewSummaryServiceImpl implements ReviewSummaryService {

    private final ReviewMapper reviewMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String CACHE_PREFIX = "review:summary:";
    private static final Duration CACHE_TTL = Duration.ofMinutes(5);
    private static final int SAMPLE_LIMIT = 100;

    /** 主题词 -> 展示文案。命中越多，要点排序越靠前。 */
    private static final LinkedHashMap<String, List<String>> TOPICS = new LinkedHashMap<>();
    static {
        TOPICS.put("风景优美", List.of("风景", "景色", "景观", "漂亮", "美", "视野"));
        TOPICS.put("文化氛围浓", List.of("历史", "文化", "古迹", "建筑", "典故", "博物馆"));
        TOPICS.put("适合亲子", List.of("亲子", "孩子", "小孩", "儿童", "带娃", "小朋友"));
        TOPICS.put("性价比高", List.of("性价比", "划算", "便宜", "实惠", "值", "价格"));
        TOPICS.put("美食丰富", List.of("好吃", "美食", "味道", "小吃", "餐饮", "特色菜"));
        TOPICS.put("交通方便", List.of("交通", "地铁", "公交", "停车", "打车", "打车方便"));
        TOPICS.put("环境整洁", List.of("干净", "整洁", "卫生", "清爽"));
        TOPICS.put("服务贴心", List.of("服务", "态度", "工作人员", "热情", "讲解"));
        TOPICS.put("拍照出片", List.of("拍照", "出片", "打卡", "照片", "网红"));
        TOPICS.put("人多需排队", List.of("排队", "人多", "拥挤", "等待", "预约", "提前订"));
    }

    @Override
    public ReviewSummaryVO getSummary(String contentType, Long contentId) {
        String type = normalizeType(contentType);
        String key = CACHE_PREFIX + type + ":" + contentId;
        try {
            Object cached = redisTemplate.opsForValue().get(key);
            if (cached instanceof ReviewSummaryVO vo) return vo;
        } catch (Exception e) {
            log.debug("读取摘要缓存失败，降级为实时计算: {}", e.getMessage());
        }

        ReviewSummaryVO summary = buildSummary(type, contentId);
        try {
            redisTemplate.opsForValue().set(key, summary, CACHE_TTL);
        } catch (Exception e) {
            log.debug("写入摘要缓存失败: {}", e.getMessage());
        }
        return summary;
    }

    @Override
    @Async
    public void refreshAsync(String contentType, Long contentId) {
        String type = normalizeType(contentType);
        String key = CACHE_PREFIX + type + ":" + contentId;
        try {
            ReviewSummaryVO summary = buildSummary(type, contentId);
            redisTemplate.opsForValue().set(key, summary, CACHE_TTL);
            log.info("点评摘要已刷新: {}/{}", type, contentId);
        } catch (Exception e) {
            // 刷新失败时删掉旧缓存，下次访问会重新生成
            try { redisTemplate.delete(key); } catch (Exception ignored) { }
            log.warn("刷新点评摘要失败: {}/{}", type, contentId, e);
        }
    }

    private ReviewSummaryVO buildSummary(String type, Long contentId) {
        ReviewSummaryVO vo = new ReviewSummaryVO();
        vo.setContentType(type);
        vo.setContentId(contentId);
        vo.setGeneratedAt(LocalDateTime.now());

        long total = reviewMapper.countApprovedByContent(type, contentId);
        vo.setReviewCount((int) total);
        if (total == 0) {
            vo.setHighlights(Collections.emptyList());
            return vo;
        }

        List<Review> reviews = reviewMapper.findApprovedForSummary(type, contentId, SAMPLE_LIMIT);
        if (reviews.isEmpty()) {
            vo.setHighlights(Collections.emptyList());
            return vo;
        }

        double avg = reviews.stream()
                .filter(r -> r.getRating() != null)
                .mapToInt(Review::getRating)
                .average().orElse(0);
        vo.setAverageRating(BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP));

        // 统计主题命中数，并为每个主题挑选最有代表性的原话
        List<TopicHit> hits = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : TOPICS.entrySet()) {
            List<Review> matched = reviews.stream()
                    .filter(r -> containsAny(r.getContent(), entry.getValue()))
                    .toList();
            if (!matched.isEmpty()) {
                hits.add(new TopicHit(entry.getKey(), matched.size(), pickRepresentative(matched)));
            }
        }
        hits.sort(Comparator.comparingInt(TopicHit::getCount).reversed());

        List<ReviewSummaryVO.Highlight> highlights = new ArrayList<>();
        for (TopicHit hit : hits) {
            if (highlights.size() >= 3) break;
            Review source = hit.getRepresentative();
            ReviewSummaryVO.Highlight h = new ReviewSummaryVO.Highlight();
            h.setText(hit.getLabel() + "（" + hit.getCount() + " 条提及）");
            h.setQuote(truncate(source.getContent(), 100));
            h.setReviewId(source.getId());
            h.setUsername(Boolean.TRUE.equals(source.getIsAnonymous()) || source.getUsername() == null
                    ? "匿名用户" : source.getUsername());
            h.setRating(source.getRating());
            highlights.add(h);
        }

        // 没有任何关键词命中时，退化为展示最高点赞的一条原话，保证"有来源"
        if (highlights.isEmpty()) {
            Review source = reviews.get(0);
            ReviewSummaryVO.Highlight h = new ReviewSummaryVO.Highlight();
            h.setText("游客真实评价");
            h.setQuote(truncate(source.getContent(), 100));
            h.setReviewId(source.getId());
            h.setUsername(Boolean.TRUE.equals(source.getIsAnonymous()) || source.getUsername() == null
                    ? "匿名用户" : source.getUsername());
            h.setRating(source.getRating());
            highlights.add(h);
        }
        vo.setHighlights(highlights);
        return vo;
    }

    private boolean containsAny(String text, List<String> keywords) {
        if (text == null) return false;
        return keywords.stream().anyMatch(text::contains);
    }

    private Review pickRepresentative(List<Review> matched) {
        return matched.stream()
                .max(Comparator.comparingInt((Review r) -> r.getLikes() == null ? 0 : r.getLikes())
                        .thenComparingInt(r -> r.getContent() == null ? 0 : r.getContent().length()))
                .orElse(matched.get(0));
    }

    private String truncate(String text, int max) {
        if (text == null) return "";
        String cleaned = text.replaceAll("\\s+", " ").trim();
        return cleaned.length() <= max ? cleaned : cleaned.substring(0, max) + "…";
    }

    private String normalizeType(String contentType) {
        return ("food".equals(contentType) || "culture".equals(contentType)) ? contentType : "spot";
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    private static class TopicHit {
        private final String label;
        private final int count;
        private final Review representative;
    }
}
