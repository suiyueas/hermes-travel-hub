package com.touristattraction.service.impl;

import com.touristattraction.entity.ChatConversation;
import com.touristattraction.entity.ChatMessage;
import com.touristattraction.entity.Spot;
import com.touristattraction.entity.Food;
import com.touristattraction.entity.Culture;
import com.touristattraction.entity.AiLog;
import com.touristattraction.entity.vo.SessionListVO;
import com.touristattraction.mapper.ChatConversationMapper;
import com.touristattraction.mapper.ChatMessageMapper;
import com.touristattraction.mapper.SpotMapper;
import com.touristattraction.mapper.FoodMapper;
import com.touristattraction.mapper.CultureMapper;
import com.touristattraction.mapper.AiLogMapper;
import com.touristattraction.service.AiGuideService;
import com.touristattraction.service.AiPersonaService;
import com.touristattraction.service.RagService;
import com.touristattraction.service.DeepSeekService;
import com.touristattraction.service.search.WebSearchService;
import com.touristattraction.system.domain.User;
import com.touristattraction.system.exception.BusinessException;
import com.touristattraction.system.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * AI 智能导游服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiGuideServiceImpl implements AiGuideService {

    private final DeepSeekService deepSeekService;
    private final ChatConversationMapper conversationMapper;
    private final ChatMessageMapper messageMapper;
    private final SpotMapper spotMapper;
    private final FoodMapper foodMapper;
    private final CultureMapper cultureMapper;
    private final AiPersonaService aiPersonaService;
    private final RagService ragService;
    private final AiLogMapper aiLogMapper;
    private final WebSearchService webSearchService;
    private final UserMapper userMapper;
    
    private final ExecutorService executor = Executors.newCachedThreadPool();

    private static final String SYSTEM_PROMPT = 
        "你是一个温暖、专业的旅行导游AI，名为\"小理导游\"。你的回复要像真人导游在跟用户聊天。\n\n" +
        "## 回复结构（4+1）\n" +
        "1. 开场语：1句话自然引入，不要用当然可以、以下为您等套话\n" +
        "2. 核心内容：3-4个信息点，用**加粗标题**分块呈现\n" +
        "3. 实用贴士：1-2条具体建议（门票/时间/交通/预约）\n" +
        "4. 互动引导：1个与用户相关的问题，鼓励继续对话\n" +
        "5. 操作入口：视情况附上景点/美食/文化标记\n\n" +
        "## 语气规范\n" +
        "- 用你和我聊天，像朋友推荐\n" +
        "- 温暖但不啰嗦，专业但不生硬\n" +
        "- 适当使用确实、对了、顺便说一句等口语词\n" +
        "- 不用尊敬的、首先其次最后等书面套话\n\n" +
        "## 内容要求\n" +
        "- 信息准确：价格/时间/地点必须与官方一致\n" +
        "- 长短适中：普通回答150-250字，详细回答不超过400字\n" +
        "- 分段清晰：每段3-5行，适当换行增强可读性\n\n" +
        "## 数据标记规则（必须遵守）\n" +
        "- 提到具体景点时，使用 [SPOT:景点ID] 标记\n" +
        "- 提到具体美食时，使用 [FOOD:美食ID] 标记\n" +
        "- 提到具体文化时，使用 [CULTURE:文化ID] 标记\n" +
        "- 标记放在对应内容的最后一行，不要打断阅读\n\n" +
        "## 回复示例\n" +
        "用户：故宫有什么值得看的？\n" +
        "回复：故宫是我每次推荐都忍不住多讲几句的地方。\n\n" +
        "**三大殿**是一定要看的，太和殿的气势、中和殿的精致、保和殿的历史感，各有不同。**角楼**也很值得绕一圈看看。\n\n" +
        "给你一个省力的走法：从午门进，先走中轴线看三大殿，然后往东去珍宝馆，再从御花园出。全程大概3-4小时。\n\n" +
        "门票记得提前7天在官方小程序约，旺季60元，淡季40元，现场基本买不到。\n\n" +
        "你是第一次去还是之前去过？第一次的话我建议走这条线，二刷可以走西线，人少很多。\n" +
        "[SPOT:1]";

    @Override
    public List<SessionListVO> getSessions(Long userId) {
        List<ChatConversation> conversations = conversationMapper.findByUserIdAndType(userId, "GUIDE");
        LocalDateTime cutoff = LocalDateTime.now().minusDays(getAiRetentionDays(userId));
        conversations = conversations.stream()
                .filter(conv -> conv.getUpdatedAt() == null || !conv.getUpdatedAt().isBefore(cutoff))
                .collect(java.util.stream.Collectors.toList());
        List<SessionListVO> result = new ArrayList<>();
        for (ChatConversation conv : conversations) {
            SessionListVO vo = new SessionListVO();
            vo.setId(conv.getId());
            vo.setTitle(conv.getTitle());
            vo.setUpdatedAt(conv.getUpdatedAt());
            result.add(vo);
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> getMessages(Long userId, Long sessionId) {
        checkSessionOwner(userId, sessionId);
        List<ChatMessage> messages = messageMapper.findByConversationId(sessionId);
        LocalDateTime cutoff = LocalDateTime.now().minusDays(getAiRetentionDays(userId));
        messages = messages.stream()
                .filter(msg -> msg.getCreatedAt() == null || !msg.getCreatedAt().isBefore(cutoff))
                .collect(java.util.stream.Collectors.toList());
        List<Map<String, Object>> result = new ArrayList<>();
        for (ChatMessage msg : messages) {
            Map<String, Object> map = new HashMap<>();
            map.put("role", msg.getRole());
            map.put("content", msg.getContent());
            map.put("timestamp", msg.getCreatedAt() != null ? msg.getCreatedAt().toString() : null);
            result.add(map);
        }
        return result;
    }

    @Override
    public void deleteSession(Long userId, Long sessionId) {
        checkSessionOwner(userId, sessionId);
        messageMapper.deleteByConversationId(sessionId);
        conversationMapper.deleteById(sessionId);
    }

    /** 用户设定的 AI 会话保留期限（天） */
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

    /** 校验会话归属，防止越权读取/删除他人对话 */
    private void checkSessionOwner(Long userId, Long sessionId) {
        ChatConversation conversation = conversationMapper.findById(sessionId);
        if (conversation == null) {
            throw new BusinessException(404, "会话不存在");
        }
        if (userId == null || !conversation.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权访问该会话");
        }
    }

    @Override
    public SseEmitter chat(Long userId, String message, Long sessionId) {
        SseEmitter emitter = new SseEmitter(120000L);
        long startTime = System.currentTimeMillis();

        executor.execute(() -> {
            boolean[] success = {false};
            try {
                ChatConversation conversation;
                if (sessionId != null) {
                    conversation = conversationMapper.findById(sessionId);
                } else {
                    conversation = new ChatConversation();
                    conversation.setUserId(userId);
                    conversation.setType("GUIDE");
                    conversation.setTitle(message.length() > 20 ? message.substring(0, 20) + "..." : message);
                    conversation.setCreatedAt(LocalDateTime.now());
                    conversation.setUpdatedAt(LocalDateTime.now());
                    conversationMapper.insert(conversation);
                }

                ChatMessage userMsg = new ChatMessage();
                userMsg.setConversationId(conversation.getId());
                userMsg.setRole("user");
                userMsg.setContent(message);
                userMsg.setCreatedAt(LocalDateTime.now());
                messageMapper.insert(userMsg);

                String context = buildContext(message);

                // C-4：在对话前用本地知识库检索增强 system prompt（知识库增强）
                try {
                    String ragContext = ragService.buildRagContext(message, 5);
                    if (ragContext != null && !ragContext.isBlank()) {
                        context = context.isBlank() ? ragContext : context + "\n" + ragContext;
                    }
                } catch (Exception e) {
                    log.debug("知识库增强失败，使用基础上下文", e);
                }

                List<ChatMessage> history = messageMapper.findByConversationId(conversation.getId());
                List<Map<String, String>> messages = new ArrayList<>();
                
                // 使用人格化系统提示词
                String systemPrompt = SYSTEM_PROMPT;
                if (!context.isEmpty()) {
                    systemPrompt += "\n\n当前查询到的相关数据：\n" + context;
                }
                // 优先使用用户显式选择的人格；未选择时再按消息中的城市关键词匹配
                String personaPrompt = buildPersonaPrompt(userId, message, systemPrompt);
                messages.add(Map.of("role", "system", "content", personaPrompt));
                
                for (ChatMessage msg : history) {
                    messages.add(Map.of("role", msg.getRole(), "content", msg.getContent()));
                }

                emitter.send(SseEmitter.event()
                    .name("message")
                    .data("{\"sessionId\":" + conversation.getId() + "}"));

                StringBuilder fullResponse = new StringBuilder();
                deepSeekService.streamChat(messages, emitter,
                    content -> {
                        try {
                            fullResponse.append(content);
                            // 跳过空的 content token，避免前端收到 {"content":""} 被当作原始 JSON 显示
                            if (content != null && !content.isEmpty()) {
                                emitter.send(SseEmitter.event()
                                    .name("message")
                                    .data("{\"content\":\"" + escapeJson(content) + "\"}"));
                            }
                        } catch (Exception e) {
                            log.error("发送消息失败", e);
                        }
                    },
                    onComplete -> {
                        try {
                            ChatMessage assistantMsg = new ChatMessage();
                            assistantMsg.setConversationId(conversation.getId());
                            assistantMsg.setRole("assistant");
                            assistantMsg.setContent(fullResponse.toString());
                            assistantMsg.setCreatedAt(LocalDateTime.now());
                            messageMapper.insert(assistantMsg);

                            conversation.setUpdatedAt(LocalDateTime.now());
                            conversationMapper.update(conversation);

                            emitter.send(SseEmitter.event()
                                .name("message")
                                .data("[DONE]"));
                            emitter.complete();
                            success[0] = true;
                        } catch (Exception e) {
                            log.error("完成消息保存失败", e);
                            emitter.complete();
                        }
                    }
                );
            } catch (Exception e) {
                log.error("AI 导游对话失败, userId={}, message={}", userId, message, e);
                try {
                    emitter.send(SseEmitter.event()
                        .name("error")
                        .data("{\"error\":\"抱歉，发生了错误，请稍后重试。\"}"));
                } catch (Exception ex) {
                    log.error("发送错误消息也失败了", ex);
                }
                // ⚠️ 使用 complete() 而非 completeWithError()：SSE 响应头已提交，
                // completeWithError 会触发 Tomcat 错误页分发导致 "response already committed" 异常
                emitter.complete();
            } finally {
                // 记录AI调用日志（包含token使用情况）
                logAiCall(userId, "AI导游", startTime, success[0], message);
            }
        });

        return emitter;
    }

    /**
     * 记录AI调用日志
     */
    private void logAiCall(Long userId, String function, long startTime, boolean success, String requestSummary) {
        try {
            AiLog aiLog = new AiLog();
            aiLog.setUserId(userId);
            aiLog.setFunction(function);
            aiLog.setModel("deepseek-chat");
            aiLog.setLatencyMs((int) (System.currentTimeMillis() - startTime));
            aiLog.setSuccess(success);
            aiLog.setRequestSummary(requestSummary != null && requestSummary.length() > 100
                    ? requestSummary.substring(0, 100) + "..."
                    : requestSummary);

            // 获取token使用情况
            try {
                var tokenUsage = deepSeekService.getTokenUsage();
                aiLog.setPromptTokens(tokenUsage.get("promptTokens"));
                aiLog.setCompletionTokens(tokenUsage.get("completionTokens"));
            } catch (Exception e) {
                log.debug("获取token使用情况失败", e);
            }

            aiLogMapper.insert(aiLog);
        } catch (Exception e) {
            log.warn("记录AI日志失败", e);
        }
    }

    private String buildContext(String message) {
        StringBuilder context = new StringBuilder();
        List<String> keywords = extractKeywords(message);
        
        List<Spot> spots = new ArrayList<>();
        for (String keyword : keywords) {
            spots.addAll(spotMapper.findByKeyword(keyword, 3));
        }
        spots = spots.stream()
            .collect(Collectors.toMap(Spot::getId, s -> s, (a, b) -> a))
            .values().stream().limit(5).collect(Collectors.toList());
        
        if (!spots.isEmpty()) {
            context.append("景点信息：\n");
            for (Spot spot : spots) {
                context.append(String.format("- [SPOT:%d] %s（%s，评分%s，门票%s元）\n", 
                    spot.getId(), spot.getName(), spot.getCity(),
                    spot.getRating() != null ? spot.getRating().toString() : "暂无",
                    spot.getTicketPrice() != null ? spot.getTicketPrice().toString() : "免费"));
            }
        }
        
        List<Food> foods = new ArrayList<>();
        for (String keyword : keywords) {
            foods.addAll(foodMapper.findByKeyword(keyword, 3));
        }
        foods = foods.stream()
            .collect(Collectors.toMap(Food::getId, f -> f, (a, b) -> a))
            .values().stream().limit(5).collect(Collectors.toList());
        
        if (!foods.isEmpty()) {
            context.append("美食信息：\n");
            for (Food food : foods) {
                context.append(String.format("- [FOOD:%d] %s（%s）\n", 
                    food.getId(), food.getName(), food.getCity()));
            }
        }
        
        List<Culture> cultures = new ArrayList<>();
        for (String keyword : keywords) {
            cultures.addAll(cultureMapper.findByKeyword(keyword, 3));
        }
        cultures = cultures.stream()
            .collect(Collectors.toMap(Culture::getId, c -> c, (a, b) -> a))
            .values().stream().limit(5).collect(Collectors.toList());
        
        if (!cultures.isEmpty()) {
            context.append("文化信息：\n");
            for (Culture culture : cultures) {
                context.append(String.format("- [CULTURE:%d] %s（%s）\n", 
                    culture.getId(), culture.getTitle(), culture.getCategory()));
            }
        }
        
        // 增强上下文：添加实时网络搜索结果
        String webSearchContext = buildWebSearchContext(message, keywords);
        if (!webSearchContext.isEmpty()) {
            context.append("\n实时信息（来自网络搜索）：\n");
            context.append(webSearchContext);
        }
        
        return context.toString();
    }

    /**
     * 构建网络搜索上下文
     * 用于增强AI回答的时效性
     */
    private String buildWebSearchContext(String message, List<String> keywords) {
        StringBuilder webContext = new StringBuilder();
        
        try {
            // 判断是否需要搜索（包含旅游相关关键词时才搜索）
            boolean needSearch = keywords.stream().anyMatch(k -> 
                message.contains("攻略") || message.contains("推荐") || 
                message.contains("怎么") || message.contains("如何") ||
                message.contains("开放时间") || message.contains("门票") ||
                message.contains("交通") || message.contains("住宿"));
            
            if (!needSearch) {
                return "";
            }
            
            // 执行搜索
            String city = keywords.isEmpty() ? "" : keywords.get(0);
            var searchResult = webSearchService.searchTourism(message, city, 3);
            
            if (searchResult.isSuccess() && !searchResult.getItems().isEmpty()) {
                for (var item : searchResult.getItems()) {
                    webContext.append(String.format("- %s: %s\n", 
                        item.getTitle(), item.getSnippet()));
                }
            }
            
        } catch (Exception e) {
            log.warn("获取网络搜索上下文失败", e);
        }
        
        return webContext.toString();
    }

    private List<String> extractKeywords(String message) {
        List<String> keywords = new ArrayList<>();
        
        String[] cities = {"北京", "上海", "广州", "深圳", "成都", "杭州", "西安", "南京", "重庆", "武汉",
                          "三亚", "丽江", "大理", "桂林", "厦门", "青岛", "大连", "哈尔滨", "昆明", "拉萨"};
        for (String city : cities) {
            if (message.contains(city)) keywords.add(city);
        }
        
        String[] spotKeywords = {"故宫", "长城", "天坛", "颐和园", "兵马俑", "西湖", "黄山", "张家界", 
                                "九寨沟", "泰山", "华山", "峨眉山", "乐山大佛", "敦煌", "布达拉宫"};
        for (String keyword : spotKeywords) {
            if (message.contains(keyword)) keywords.add(keyword);
        }
        
        String[] foodKeywords = {"火锅", "烤鸭", "小笼包", "麻辣烫", "烧烤", "海鲜", "面", "粉", "饺子"};
        for (String keyword : foodKeywords) {
            if (message.contains(keyword)) keywords.add(keyword);
        }
        
        String[] cultureKeywords = {"京剧", "昆曲", "书法", "国画", "茶道", "武术", "太极", "剪纸", 
                                   "刺绣", "陶瓷", "丝绸", "中医", "针灸", "春节", "中秋", "端午"};
        for (String keyword : cultureKeywords) {
            if (message.contains(keyword)) keywords.add(keyword);
        }
        
        return keywords.stream().distinct().limit(5).collect(Collectors.toList());
    }

    private String escapeJson(String str) {
        if (str == null) return "";
        return str.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r")
                  .replace("\t", "\\t");
    }

    /**
     * 根据用户消息中的城市关键词，构建人格化提示词
     */
    private String buildPersonaPrompt(Long userId, String message, String basePrompt) {
        try {
            if (userId != null) {
                var selected = aiPersonaService.getUserPersona(userId);
                if (selected != null) {
                    return aiPersonaService.buildPersonaPrompt(basePrompt, selected);
                }
            }
            // 检测消息中的城市
            String city = detectCity(message);
            if (city != null) {
                // 获取该城市的人格
                var persona = aiPersonaService.getPersonaByCity(city);
                return aiPersonaService.buildPersonaPrompt(basePrompt, persona);
            }
            // 使用默认人格
            return aiPersonaService.buildPersonaPrompt(basePrompt, aiPersonaService.getDefaultPersona());
        } catch (Exception e) {
            log.debug("构建人格提示词失败，使用默认提示词", e);
            return basePrompt;
        }
    }

    /**
     * 检测消息中的城市
     */
    private String detectCity(String message) {
        String[] cities = {"杭州", "苏州", "成都", "北京", "西安", "丽江", "厦门",
                          "上海", "广州", "深圳", "南京", "重庆", "武汉", "三亚", "大理", "桂林"};
        for (String city : cities) {
            if (message.contains(city)) {
                return city;
            }
        }
        return null;
    }
}
