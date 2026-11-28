package com.touristattraction.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.entity.AiLog;
import com.touristattraction.entity.Spot;
import com.touristattraction.entity.dto.RecommendChatDTO;
import com.touristattraction.entity.dto.SpotQueryDTO;
import com.touristattraction.entity.vo.SpotVO;
import com.touristattraction.entity.ChatConversation;
import com.touristattraction.entity.ChatMessage;
import com.touristattraction.entity.Favorite;
import com.touristattraction.mapper.AiLogMapper;
import com.touristattraction.mapper.FavoriteMapper;
import com.touristattraction.mapper.SpotMapper;
import com.touristattraction.service.AiPersonaService;
import com.touristattraction.service.DeepSeekService;
import com.touristattraction.service.MemoryService;
import com.touristattraction.service.RagService;
import com.touristattraction.service.RecommendService;
import com.touristattraction.service.SessionService;
import com.touristattraction.service.recommendation.CollaborativeFilterService;
import com.touristattraction.service.recommendation.CollaborativeFilterResult;
import com.touristattraction.service.recommendation.CrowdEstimator;
import com.touristattraction.system.config.DeepSeekConfig;
import com.touristattraction.system.domain.User;
import com.touristattraction.system.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * 推荐服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendServiceImpl implements RecommendService {

    private final SpotMapper spotMapper;
    private final FavoriteMapper favoriteMapper;
    private final DeepSeekService deepSeekService;
    private final DeepSeekConfig deepSeekConfig;
    private final AiLogMapper aiLogMapper;
    private final ObjectMapper objectMapper;
    private final UserMapper userMapper;
    private final SessionService sessionService;
    private final MemoryService memoryService;
    private final CollaborativeFilterService collaborativeFilterService;
    private final AiPersonaService aiPersonaService;
    private final RagService ragService;

    private static final int MAX_HISTORY_MESSAGES = 20; // 最多加载 20 条历史消息
    private static final String SYSTEM_PROMPT_TEMPLATE = """
            你是「小理」，一位专业且友好的 AI 旅行顾问。你的职责是：
            1. 根据用户的需求推荐合适的旅游景点
            2. 提供实用的旅行建议（行程安排、预算参考、最佳季节等）
            3. 回答旅行相关的问题

            回答要求：
            - 使用中文回复，语气亲切自然
            - 推荐景点时请给出具体的景点名称、所在城市、特色亮点
            - 适当使用 Markdown 加粗突出关键信息
            - 如果用户的问题与旅行无关，礼貌地引导回旅行话题
            - 回答简洁有条理，避免过长的段落
            - 提到下面景点数据中的具体景点时，在该段末尾用 [SPOT:ID] 标记来源（ID 见每行 [ID:数字]）；
              只标记真实给出的 ID，没有对应数据时不要编造标记
            %s

            以下是平台上的景点数据，供你推荐时参考：
            """;

    @Override
    public SseEmitter chatRecommend(RecommendChatDTO dto, Long userId) {
        SseEmitter emitter = new SseEmitter(120000L);
        long startTime = System.currentTimeMillis();

        // conversationId 现在对应数据库会话ID
        Long conversationId = null;
        String convIdStr = dto.getConversationId();
        if (convIdStr != null && !convIdStr.isBlank()) {
            try {
                conversationId = Long.valueOf(convIdStr);
            } catch (NumberFormatException e) {
                // 旧的UUID格式，忽略，将创建新会话
            }
        }

        // 异步执行 AI 调用
        Long finalConversationId = conversationId;
        CompletableFuture.runAsync(() -> {
            boolean success = false;
            Long activeConvId = finalConversationId;
            try {
                // 如果没有有效会话ID，创建新会话
                if (activeConvId == null) {
                    ChatConversation newConv = sessionService.createSession(userId, "RECOMMEND", "新对话", null);
                    activeConvId = newConv.getId();
                    // 将会话ID通过SSE发送给前端
                    try {
                        String convData = objectMapper.writeValueAsString(
                                Map.of("type", "session", "sessionId", activeConvId));
                        emitter.send(SseEmitter.event().data(convData));
                    } catch (Exception e) {
                        log.warn("发送会话ID失败", e);
                    }
                }

                // 1. 获取用户偏好（关闭个性化后不注入画像）
                String userContext = userId != null && !isPersonalizationEnabled(userId)
                        ? "用户已关闭个性化推荐，请仅基于通用知识回答。" : buildUserContext(userId);

                // 2. 获取景点数据构建上下文
                String spotContext = buildSpotContext();

                // 3. 构建 system prompt（注入用户偏好与用户选择的人格）
                String systemPrompt = String.format(SYSTEM_PROMPT_TEMPLATE, userContext) + spotContext;
                // C-4：RAG 知识库增强，检索结果含 [SPOT:id] 等来源标记
                try {
                    String ragContext = ragService.buildRagContext(dto.getMessage(), 5);
                    if (ragContext != null && !ragContext.isBlank()) systemPrompt += "\n" + ragContext;
                } catch (Exception ignored) {
                    // 知识库不可用时不阻断推荐对话
                }
                if (userId != null) {
                    try {
                        var persona = aiPersonaService.getUserPersona(userId);
                        if (persona != null) systemPrompt = aiPersonaService.buildPersonaPrompt(systemPrompt, persona);
                    } catch (Exception ignored) {
                        // 人格注入失败不影响基础推荐
                    }
                }

                // 4. 构建消息列表
                List<Map<String, String>> messages = new ArrayList<>();
                messages.add(Map.of("role", "system", "content", systemPrompt));

                // 从数据库加载历史对话（按用户设定的保留期限过滤，最近N条）
                List<ChatMessage> dbMessages = sessionService.getMessages(userId, activeConvId);
                LocalDateTime cutoff = LocalDateTime.now().minusDays(getAiRetentionDays(userId));
                List<ChatMessage> retained = dbMessages.stream()
                        .filter(m -> m.getCreatedAt() == null || !m.getCreatedAt().isBefore(cutoff))
                        .collect(Collectors.toList());
                int start = Math.max(0, retained.size() - MAX_HISTORY_MESSAGES);
                for (int i = start; i < retained.size(); i++) {
                    ChatMessage dbMsg = retained.get(i);
                    messages.add(Map.of("role", dbMsg.getRole(), "content", dbMsg.getContent()));
                }

                // 当前用户消息
                messages.add(Map.of("role", "user", "content", dto.getMessage()));

                // 保存用户消息到数据库
                sessionService.addMessage(userId, activeConvId, "user", dto.getMessage(), null);

                // 5. 调用 DeepSeek 流式接口，流结束后保存 AI 回复
                Long savedConvId = activeConvId;
                deepSeekService.streamChat(messages, emitter, null, fullResponse -> {
                    // 流结束后保存 AI 回复到数据库
                    if (fullResponse != null && !fullResponse.isEmpty()) {
                        sessionService.addMessage(userId, savedConvId, "assistant", fullResponse, null);
                    }
                    // 自动更新会话标题（从首条用户消息提取）
                    sessionService.updateSessionTitle(savedConvId);
                });

                success = true;
            } catch (Exception e) {
                log.error("对话式推荐失败", e);
                try {
                    emitter.send(SseEmitter.event().data("抱歉，AI 暂时无法响应，请稍后再试。"));
                    emitter.complete();
                } catch (Exception ex) {
                    try { emitter.complete(); } catch (Exception ignored) {}
                }
            } finally {
                // 记录 AI 调用日志
                logAiCall(userId, "对话式推荐", startTime, success, dto.getMessage());
            }
        });

        return emitter;
    }

    @Override
    public List<SpotVO> structuredRecommend(SpotQueryDTO query) {
        // 先用 MySQL 缩小候选集，后续交给 AI 排序
        List<Spot> spots = spotMapper.findByCondition(query);
        return spots.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public List<SpotVO> profileRecommend(Long userId, Integer limit) {
        List<SpotVO> result = new ArrayList<>();

        // 隐私：关闭个性化后直接回到热门推荐，不使用用户画像/收藏
        if (userId != null && !isPersonalizationEnabled(userId)) {
            return spotMapper.findHotSpots(limit).stream()
                    .map(this::toVO).collect(Collectors.toList());
        }

        try {
            if (userId != null) {
                List<Spot> userFavorites = favoriteMapper.findByUserId(userId).stream()
                        .map(fav -> spotMapper.findById(fav.getSpotId()))
                        .filter(spot -> spot != null)
                        .collect(Collectors.toList());

                if (!userFavorites.isEmpty()) {
                    Set<String> preferredTags = new HashSet<>();
                    for (Spot fav : userFavorites) {
                        if (fav.getTags() != null) {
                            preferredTags.addAll(Arrays.asList(fav.getTags().split(",")));
                        }
                    }

                    List<Spot> allSpots = spotMapper.findHotSpots(100);
                    Map<Long, Integer> scoreMap = new HashMap<>();

                    for (Spot spot : allSpots) {
                        if (userFavorites.stream().anyMatch(f -> f.getId().equals(spot.getId()))) {
                            continue;
                        }

                        int score = 0;
                        if (spot.getTags() != null) {
                            for (String tag : spot.getTags().split(",")) {
                                if (preferredTags.contains(tag)) {
                                    score += 10;
                                }
                            }
                        }
                        int reviewCount = spot.getReviewCount() == null ? 0 : spot.getReviewCount();
                        score += reviewCount / 10;
                        // 预测拥挤度降权：长期点评量越多，估算指数越高，优先推荐相对清净的景点
                        int crowdIndex = CrowdEstimator.estimate(reviewCount / 2, LocalDate.now());
                        if (crowdIndex >= 60) score -= 5;

                        if (score > 0) {
                            scoreMap.put(spot.getId(), score);
                        }
                    }

                    result = scoreMap.entrySet().stream()
                            .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                            .limit(limit)
                            .map(entry -> toVO(spotMapper.findById(entry.getKey())))
                            .collect(Collectors.toList());
                }
            }
        } catch (Exception e) {
            log.error("个性化推荐失败: {}", e.getMessage());
        }

        if (result.size() < limit) {
            List<Spot> hotSpots = spotMapper.findHotSpots(limit - result.size());
            for (Spot spot : hotSpots) {
                if (result.stream().noneMatch(r -> r.getId().equals(spot.getId()))) {
                    result.add(toVO(spot));
                }
            }
        }

        return result;
    }

    /**
     * Spot → SpotVO 转换：BeanUtils 对类型不同的字段（String images → List<String>）不会拷贝，
     * 必须手动解析 JSON，否则前端拿不到图片
     */
    private SpotVO toVO(Spot spot) {
        SpotVO vo = new SpotVO();
        BeanUtils.copyProperties(spot, vo);
        if (spot.getImages() != null && !spot.getImages().isEmpty()) {
            try {
                vo.setImages(objectMapper.readValue(spot.getImages(), new TypeReference<List<String>>() {}));
            } catch (Exception e) {
                vo.setImages(Collections.emptyList());
            }
        } else {
            vo.setImages(Collections.emptyList());
        }
        return vo;
    }

    @Override
    public List<String> getRecommendReasons(Long userId, Long spotId) {
        List<String> reasons = new ArrayList<>();
        try {
            Spot spot = spotMapper.findById(spotId);
            if (spot == null) return reasons;

            // 获取用户收藏的景点，找相似标签
            if (userId != null) {
                List<Spot> userFavorites = getUserFavoriteSpots(userId);
                for (Spot fav : userFavorites) {
                    if (fav.getId().equals(spotId)) continue;
                    List<String> commonTags = findCommonTags(fav.getTags(), spot.getTags());
                    if (!commonTags.isEmpty()) {
                        reasons.add(String.format("您收藏了「%s」，这个景点同样以%s著称",
                                fav.getName(), String.join("、", commonTags.subList(0, Math.min(2, commonTags.size())))));
                        if (reasons.size() >= 2) break;
                    }
                }
            }

            // 基于评分
            if (spot.getRating() != null && spot.getRating().doubleValue() >= 4.5) {
                reasons.add(String.format("该景点评分 %.1f，深受游客好评", spot.getRating()));
            }

            // 基于标签
            if (spot.getTags() != null) {
                List<String> tags = parseTags(spot.getTags());
                if (!tags.isEmpty()) {
                    reasons.add(String.format("主打%s主题，适合喜欢%s的旅行者",
                            tags.get(0), tags.get(0)));
                }
            }

            // 基于价格
            if (spot.getTicketPrice() != null && spot.getTicketPrice().doubleValue() == 0) {
                reasons.add("免费开放，性价比极高");
            }

        } catch (Exception e) {
            log.warn("获取推荐理由失败", e);
        }
        return reasons.isEmpty() ? List.of("基于您的浏览偏好推荐") : reasons;
    }

    @Override
    public void submitFeedback(Long userId, Long spotId, String reason) {
        try {
            AiLog aiLog = new AiLog();
            aiLog.setUserId(userId);
            aiLog.setFunction("推荐反馈");
            aiLog.setModel("feedback");
            aiLog.setSuccess(true);
            aiLog.setRequestSummary(String.format("spotId=%d, reason=%s", spotId, reason));
            aiLogMapper.insert(aiLog);
        } catch (Exception e) {
            log.warn("记录推荐反馈失败", e);
        }
    }

    private List<Spot> getUserFavoriteSpots(Long userId) {
        if (userId == null) return Collections.emptyList();
        try {
            // 真实读取用户收藏的景点；无收藏时返回空列表，由调用方给出兜底文案
            List<Spot> spots = new ArrayList<>();
            for (Favorite fav : favoriteMapper.findByUserId(userId)) {
                if (!"spot".equals(fav.getItemType()) && fav.getItemType() != null) continue;
                Long spotId = fav.getItemId() != null ? fav.getItemId() : fav.getSpotId();
                if (spotId == null) continue;
                Spot spot = spotMapper.findById(spotId);
                if (spot != null) spots.add(spot);
            }
            return spots;
        } catch (Exception e) {
            log.warn("读取用户收藏景点失败, userId={}", userId, e);
            return Collections.emptyList();
        }
    }

    private List<String> findCommonTags(String tags1, String tags2) {
        List<String> t1 = parseTags(tags1);
        List<String> t2 = parseTags(tags2);
        return t1.stream().filter(t2::contains).collect(Collectors.toList());
    }

    private List<String> parseTags(String tagsJson) {
        if (tagsJson == null || tagsJson.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(tagsJson, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    // ═══════════════════════════════════════════
    // 私有辅助方法
    // ═══════════════════════════════════════════

    /**
     * 构建用户偏好上下文（注入到 system prompt）
     * 结合记忆增强系统，提供更精准的个性化上下文
     */
    private boolean isPersonalizationEnabled(Long userId) {
        if (userId == null) return false;
        try {
            User user = userMapper.findById(userId);
            return user == null || user.getPersonalizationEnabled() == null || user.getPersonalizationEnabled();
        } catch (Exception e) {
            return true;
        }
    }

    private int getAiRetentionDays(Long userId) {
        if (userId == null) return 30;
        try {
            User user = userMapper.findById(userId);
            if (user == null || user.getAiRetentionDays() == null) return 30;
            return Math.max(1, Math.min(user.getAiRetentionDays(), 365));
        } catch (Exception e) {
            return 30;
        }
    }

    private String buildUserContext(Long userId) {
        if (userId == null) {
            return "";
        }
        try {
            StringBuilder sb = new StringBuilder("\n当前用户的旅行偏好：\n");

            // 1. 获取基础偏好（从用户表）
            User user = userMapper.findById(userId);
            if (user != null && user.getPreferences() != null && !user.getPreferences().isBlank()) {
                try {
                    Map<String, Object> prefMap = objectMapper.readValue(user.getPreferences(), new TypeReference<>() {});
                    if (prefMap.containsKey("tags")) {
                        @SuppressWarnings("unchecked")
                        List<String> tags = (List<String>) prefMap.get("tags");
                        if (tags != null && !tags.isEmpty()) {
                            sb.append("- 偏好类型：").append(String.join("、", tags)).append("\n");
                        }
                    }
                    if (prefMap.containsKey("budget")) {
                        sb.append("- 预算水平：").append(prefMap.get("budget")).append("\n");
                    }
                } catch (Exception e) {
                    sb.append("- 偏好描述：").append(user.getPreferences()).append("\n");
                }
            }

            // 2. 获取记忆增强上下文（从记忆系统）
            try {
                String memoryContext = memoryService.generateRecommendationContext(userId);
                if (memoryContext != null && !memoryContext.equals("{}")) {
                    Map<String, Object> memoryMap = objectMapper.readValue(memoryContext, new TypeReference<>() {});

                    // 提取画像摘要
                    if (memoryMap.containsKey("summary")) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> summary = (Map<String, Object>) memoryMap.get("summary");
                        if (summary.containsKey("styles")) {
                            sb.append("- 旅行风格偏好：").append(summary.get("styles")).append("\n");
                        }
                        if (summary.containsKey("personality")) {
                            sb.append("- 性格标签：").append(summary.get("personality")).append("\n");
                        }
                        if (summary.containsKey("budgetLevel")) {
                            sb.append("- 预算水平：").append(summary.get("budgetLevel")).append("\n");
                        }
                        if (summary.containsKey("pace")) {
                            sb.append("- 行程节奏偏好：").append(summary.get("pace")).append("\n");
                        }
                        if (summary.containsKey("totalTrips")) {
                            sb.append("- 累计出行次数：").append(summary.get("totalTrips")).append("\n");
                        }
                    }

                    // 提取记忆关键信息
                    if (memoryMap.containsKey("topMemories")) {
                        @SuppressWarnings("unchecked")
                        Map<String, List<String>> memories = (Map<String, List<String>>) memoryMap.get("topMemories");
                        if (memories.containsKey("spot")) {
                            sb.append("- 景点偏好记忆：").append(String.join("、", memories.get("spot").subList(0, Math.min(5, memories.get("spot").size())))).append("\n");
                        }
                        if (memories.containsKey("food")) {
                            sb.append("- 美食偏好记忆：").append(String.join("、", memories.get("food").subList(0, Math.min(3, memories.get("food").size())))).append("\n");
                        }
                        if (memories.containsKey("travel_style")) {
                            sb.append("- 出行习惯：").append(String.join("、", memories.get("travel_style").subList(0, Math.min(3, memories.get("travel_style").size())))).append("\n");
                        }
                    }
                }
            } catch (Exception e) {
                log.debug("获取记忆上下文失败，使用基础偏好", e);
            }

            return sb.toString();
        } catch (Exception e) {
            log.warn("获取用户偏好失败", e);
            return "";
        }
    }

    /**
     * 构建景点数据上下文（注入到 system prompt）
     */
    private String buildSpotContext() {
        try {
            List<Spot> spots = spotMapper.findSpotSummaries(50);
            StringBuilder sb = new StringBuilder();
            for (Spot spot : spots) {
                sb.append(String.format("- [ID:%d] %s（%s·%s）| 评分: %s | 门票: %s元 | 标签: %s | %s\n",
                        spot.getId(),
                        spot.getName(),
                        spot.getProvince(),
                        spot.getCity(),
                        spot.getRating(),
                        spot.getTicketPrice(),
                        spot.getTags(),
                        spot.getSummary() != null && spot.getSummary().length() > 60
                                ? spot.getSummary().substring(0, 60) + "..."
                                : spot.getSummary()));
            }
            return sb.toString();
        } catch (Exception e) {
            log.warn("获取景点数据失败，将不注入上下文", e);
            return "（景点数据暂时不可用）\n";
        }
    }

    /**
     * 记录 AI 调用日志
     */
    private void logAiCall(Long userId, String function, long startTime, boolean success, String requestSummary) {
        try {
            AiLog aiLog = new AiLog();
            aiLog.setUserId(userId);
            aiLog.setFunction(function);
            aiLog.setModel(deepSeekConfig.getDefaultModel());
            aiLog.setLatencyMs((int) (System.currentTimeMillis() - startTime));
            aiLog.setSuccess(success);
            aiLog.setRequestSummary(requestSummary != null && requestSummary.length() > 100
                    ? requestSummary.substring(0, 100) + "..."
                    : requestSummary);
            aiLogMapper.insert(aiLog);
        } catch (Exception e) {
            log.warn("记录 AI 日志失败", e);
        }
    }

    @Override
    public List<Long> collaborativeRecommend(Long userId, int limit, String type) {
        try {
            CollaborativeFilterResult result;
            switch (type.toLowerCase()) {
                case "user":
                    result = collaborativeFilterService.userBasedRecommend(userId, limit);
                    break;
                case "item":
                    result = collaborativeFilterService.itemBasedRecommend(userId, limit);
                    break;
                case "hybrid":
                default:
                    result = collaborativeFilterService.hybridRecommend(userId, limit);
                    break;
            }

            log.debug("协同过滤推荐: userId={}, type={}, results={}", userId, type, result.getRecommendedSpotIds().size());
            return result.getRecommendedSpotIds();

        } catch (Exception e) {
            log.error("协同过滤推荐失败: userId={}, type={}", userId, type, e);
            return Collections.emptyList();
        }
    }

}