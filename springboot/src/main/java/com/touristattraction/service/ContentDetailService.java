package com.touristattraction.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.system.exception.BusinessException;
import com.touristattraction.entity.Culture;
import com.touristattraction.entity.Food;
import com.touristattraction.entity.Spot;
import com.touristattraction.entity.dto.DetailSection;
import com.touristattraction.mapper.CultureMapper;
import com.touristattraction.mapper.FoodMapper;
import com.touristattraction.mapper.SpotMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 景点 / 美食 / 文化的结构化详细介绍：AI 生成、解析与持久化。
 *
 * <p>介绍以 [{title, body}] 数组存储，与 summary/content 中的"故事"文本区分。
 * 生成结果会同时写入数据库、清除详情缓存并同步 RAG 知识库。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContentDetailService {

    private final SpotMapper spotMapper;
    private final FoodMapper foodMapper;
    private final CultureMapper cultureMapper;
    private final DeepSeekService deepSeekService;
    private final RagService ragService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    /** 每类内容的固定分段标题，保证三段式展示风格一致 */
    private static final List<String> SPOT_SECTIONS = List.of("景点概览", "核心看点", "最佳游览时间", "交通与路线", "游玩贴士");
    private static final List<String> FOOD_SECTIONS = List.of("菜品特色", "风味与食材", "推荐吃法", "饮食文化", "点单建议");
    private static final List<String> CULTURE_SECTIONS = List.of("文化概览", "历史渊源", "核心价值", "传承现状", "体验方式");

    /** 读取已保存的详细介绍 JSON（供后台编辑器回填） */
    public String loadSaved(String type, Long id) {
        return switch (type) {
            case "spot" -> {
                Spot s = spotMapper.findById(id);
                yield s == null ? null : s.getDetail();
            }
            case "food" -> {
                Food f = foodMapper.findById(id);
                yield f == null ? null : f.getDetail();
            }
            case "culture" -> {
                Culture c = cultureMapper.findById(id);
                yield c == null ? null : c.getDetail();
            }
            default -> throw new BusinessException(400, "不支持的内容类型: " + type);
        };
    }

    /** 批量补全缺失的详细介绍，返回成功生成数量 */
    public int generateMissing(String type, int limit) {
        List<Long> ids = switch (type) {
            case "spot" -> spotMapper.findIdsWithoutDetail(limit);
            case "food" -> foodMapper.findIdsWithoutDetail(limit);
            case "culture" -> cultureMapper.findIdsWithoutDetail(limit);
            default -> throw new BusinessException(400, "不支持的内容类型: " + type);
        };
        int count = 0;
        String firstError = null;
        for (Long id : ids) {
            try {
                generateAndSave(type, id);
                count++;
            } catch (Exception e) {
                if (firstError == null) firstError = e.getMessage();
                log.warn("批量生成详细介绍失败: type={}, id={}, msg={}", type, id, e.getMessage());
            }
        }
        if (count == 0 && !ids.isEmpty()) {
            throw new BusinessException(500, "AI 生成全部失败：" + (firstError == null ? "未知错误" : firstError)
                    + "。请检查 DEEPSEEK_API_KEY 是否已配置，以及网络是否可访问 AI 服务");
        }
        return count;
    }

    /** 生成并保存详细介绍，返回分段列表 */
    public List<DetailSection> generateAndSave(String type, Long id) {
        String source = loadSource(type, id);
        String prompt = buildPrompt(type, source);
        String raw = deepSeekService.chat(prompt);
        List<DetailSection> sections = parse(raw);
        if (sections.isEmpty()) {
            throw new BusinessException(502, "AI 未返回有效的详细介绍，请重试或手动填写");
        }
        save(type, id, sections);
        return sections;
    }

    /** 解析已保存的详细介绍 JSON；无效内容返回空列表 */
    public List<DetailSection> parse(String detailJson) {
        if (detailJson == null || detailJson.isBlank()) return List.of();
        try {
            JsonNode node = objectMapper.readTree(extractJsonArray(detailJson));
            if (!node.isArray()) return List.of();
            List<DetailSection> result = new ArrayList<>();
            for (JsonNode item : node) {
                String title = item.path("title").asText("").trim();
                String body = item.path("body").asText("").trim();
                if (title.isEmpty() && body.isEmpty()) continue;
                result.add(new DetailSection(
                        title.length() > 30 ? title.substring(0, 30) : title,
                        body.length() > 800 ? body.substring(0, 800) : body));
                if (result.size() >= 8) break;
            }
            return result;
        } catch (Exception e) {
            log.warn("详细介绍 JSON 解析失败: {}", e.getMessage());
            return List.of();
        }
    }

    private String loadSource(String type, Long id) {
        return switch (type) {
            case "spot" -> {
                Spot s = spotMapper.findById(id);
                if (s == null) throw new BusinessException(404, "景点不存在");
                yield join("名称", s.getName(), "分类", s.getCategory(), "位置",
                        s.getProvince() + " " + s.getCity() + " " + s.getAddress(),
                        "标签", s.getTags(), "现有简介", s.getSummary(),
                        "开放时间", s.getOpeningHours(), "门票", String.valueOf(s.getTicketPrice()),
                        "建议游玩时长", String.valueOf(s.getSuggestedDuration()));
            }
            case "food" -> {
                Food f = foodMapper.findById(id);
                if (f == null) throw new BusinessException(404, "美食不存在");
                yield join("名称", f.getName(), "分类", f.getCategory(), "城市", f.getCity(),
                        "标签", f.getTags(), "现有简介", f.getSummary());
            }
            case "culture" -> {
                Culture c = cultureMapper.findById(id);
                if (c == null) throw new BusinessException(404, "文化内容不存在");
                yield join("名称", c.getTitle(), "分类", c.getCategory(), "地区", c.getRegion(),
                        "年代", c.getEra(), "状态", c.getStatus(), "传承人", c.getInheritors(),
                        "现有内容", stripHtml(c.getContent()));
            }
            default -> throw new BusinessException(400, "不支持的内容类型: " + type);
        };
    }

    private String buildPrompt(String type, String source) {
        List<String> titles = switch (type) {
            case "spot" -> SPOT_SECTIONS;
            case "food" -> FOOD_SECTIONS;
            case "culture" -> CULTURE_SECTIONS;
            default -> throw new BusinessException(400, "不支持的内容类型: " + type);
        };
        StringBuilder sb = new StringBuilder();
        sb.append("你是旅游内容编辑。请基于下面已有资料，为")
                .append("spot".equals(type) ? "景点" : "food".equals(type) ? "美食" : "文化体验")
                .append("撰写结构化详细介绍。\n\n")
                .append("要求：\n")
                .append("1) 严格输出 JSON 数组，不要输出解释、标题或 Markdown 代码块；\n")
                .append("2) 数组固定 5 个对象，字段为 title 和 body，title 依次使用：")
                .append(String.join("、", titles)).append("；\n")
                .append("3) 每段 body 80~150 个汉字，语言具体、有信息量，围绕资料事实展开；\n")
                .append("4) 资料未提供的信息不要编造，可写“暂无公开资料，建议现场咨询”；\n")
                .append("5) 不要重复资料原文，也不要写故事/传说类虚化段落。\n\n")
                .append("已有资料：\n").append(source);
        return sb.toString();
    }

    private void save(String type, Long id, List<DetailSection> sections) {
        String json;
        try {
            json = objectMapper.writeValueAsString(sections);
        } catch (Exception e) {
            throw new BusinessException(500, "详细介绍序列化失败");
        }
        switch (type) {
            case "spot" -> {
                Spot s = new Spot();
                s.setId(id);
                s.setDetail(json);
                spotMapper.update(s);
            }
            case "food" -> {
                Food f = new Food();
                f.setId(id);
                f.setDetail(json);
                foodMapper.update(f);
            }
            case "culture" -> {
                Culture c = new Culture();
                c.setId(id);
                c.setDetail(json);
                cultureMapper.update(c);
            }
            default -> throw new BusinessException(400, "不支持的内容类型: " + type);
        }
        redisTemplate.delete(cacheKey(type, id));
        try {
            ragService.syncEntity(type, id);
        } catch (Exception e) {
            // 知识库同步失败不影响详情本身，后续可由 RAG 定时任务补齐
            log.warn("详细介绍已保存，但 RAG 同步失败: type={}, id={}, msg={}", type, id, e.getMessage());
        }
    }

    /** 管理端编辑后清除详情缓存，避免用户端仍读到旧内容 */
    public void evictCache(String type, Long id) {
        redisTemplate.delete(cacheKey(type, id));
    }

    private String cacheKey(String type, Long id) {
        return switch (type) {
            case "spot" -> "spots:" + id;
            case "food" -> "foods:" + id;
            case "culture" -> "cultures:" + id;
            default -> type + ":" + id;
        };
    }

    private String extractJsonArray(String raw) {
        String text = raw.trim();
        int start = text.indexOf('[');
        int end = text.lastIndexOf(']');
        if (start >= 0 && end > start) return text.substring(start, end + 1);
        return text;
    }

    private String join(Object... kv) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < kv.length; i += 2) {
            Object v = kv[i + 1];
            if (v == null || (v instanceof String s && s.isBlank())) continue;
            sb.append(kv[i]).append("：").append(v).append("\n");
        }
        return sb.toString();
    }

    private String stripHtml(String html) {
        return html == null ? "" : html.replaceAll("<[^>]+>", "").trim();
    }
}
