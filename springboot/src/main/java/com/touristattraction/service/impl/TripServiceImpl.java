package com.touristattraction.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.entity.ChatConversation;
import com.touristattraction.entity.Spot;
import com.touristattraction.entity.Trip;
import com.touristattraction.entity.dto.TripGenerateDTO;
import com.touristattraction.mapper.SpotMapper;
import com.touristattraction.mapper.TripMapper;
import com.touristattraction.service.DeepSeekService;
import com.touristattraction.service.SessionService;
import com.touristattraction.service.TripService;
import com.touristattraction.system.config.DeepSeekConfig;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.User;
import com.touristattraction.system.exception.BusinessException;
import com.touristattraction.system.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 行程服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TripServiceImpl implements TripService {

    private final TripMapper tripMapper;
    private final SpotMapper spotMapper;
    private final DeepSeekService deepSeekService;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;
    private final SessionService sessionService;

    @Override
    @Transactional
    public Trip generateTrip(Long userId, TripGenerateDTO dto) {
        // 1. 获取景点列表
        List<Spot> spots;
        if (dto.getSpotIds() != null && !dto.getSpotIds().isEmpty()) {
            spots = spotMapper.findByIds(dto.getSpotIds());
            if (spots.isEmpty()) {
                throw new BusinessException(400, "未找到有效景点");
            }
        } else {
            spots = spotMapper.findHotSpots(20);
        }

        // 2. 获取用户偏好
        String userPrefs = "";
        if (userId != null) {
            try {
                User user = userMapper.findById(userId);
                if (user != null && user.getPreferences() != null && !user.getPreferences().isBlank()) {
                    userPrefs = user.getPreferences();
                }
            } catch (Exception e) {
                log.warn("获取用户偏好失败", e);
            }
        }

        // 3. 构建景点摘要
        String spotSummary = spots.stream()
                .map(s -> String.format("- %s（%s·%s）| 评分:%s | 门票:%s元 | 标签:%s",
                        s.getName(), s.getProvince(), s.getCity(),
                        s.getRating(), s.getTicketPrice(), s.getTags()))
                .collect(Collectors.joining("\n"));

        // 4. 构建 Prompt
        String prompt = buildTripGeneratePrompt(dto, spotSummary, userPrefs);
        log.info("行程生成 Prompt 长度: {}", prompt.length());

        // 5. 调用 DeepSeek 生成行程
        String aiResponse;
        try {
            aiResponse = deepSeekService.chat(prompt);
            log.info("AI 返回行程内容长度: {}", aiResponse != null ? aiResponse.length() : 0);
            log.debug("AI 返回内容: {}", aiResponse);
        } catch (Exception e) {
            log.error("AI 生成行程失败", e);
            throw new BusinessException("AI 行程生成失败: " + e.getMessage());
        }

        // 6. 解析 AI 返回的 JSON
        String planData = null;
        String budgetDetail = null;
        String title = "AI 生成行程";

        try {
            // 提取 JSON 部分（AI 可能返回带 markdown 代码块的格式）
            String jsonStr = extractJson(aiResponse);
            log.info("提取的 JSON 长度: {}", jsonStr.length());
            Map<String, Object> result = objectMapper.readValue(jsonStr, new TypeReference<>() {});

            if (result.containsKey("planData")) {
                Object planDataObj = result.get("planData");
                planDataObj = validateAndFixSpotIds(planDataObj);
                planData = objectMapper.writeValueAsString(planDataObj);
            }
            if (result.containsKey("budgetDetail")) {
                budgetDetail = objectMapper.writeValueAsString(result.get("budgetDetail"));
            }
            if (result.containsKey("title")) {
                title = (String) result.get("title");
            }
        } catch (Exception e) {
            log.warn("解析 AI 返回的行程 JSON 失败，尝试直接使用原始响应", e);
            // 尝试直接使用原始响应作为 planData（标记为纯文本）
            planData = "[{\"title\":\"行程内容（格式异常，请重新生成）\",\"spots\":[]}]";
        }

        // 7. 保存行程
        Trip trip = new Trip();
        trip.setUserId(userId);
        trip.setTitle(title);
        trip.setDays(dto.getDays());
        trip.setBudgetTotal(dto.getTotalBudget());
        trip.setStartDate(dto.getStartDate());
        trip.setPlanData(planData);
        trip.setBudgetDetail(budgetDetail);
        trip.setStatus("DRAFT");
        tripMapper.insert(trip);

        // 创建关联会话
        ChatConversation conv = sessionService.createSession(userId, "TRIP", title, trip.getId());
        // 更新 trip 的 conversation_id
        trip.setConversationId(conv.getId());
        tripMapper.update(trip);

        return tripMapper.findById(trip.getId());
    }

    @Override
    public Trip getTripById(Long id) {
        Trip trip = tripMapper.findById(id);
        if (trip == null) {
            throw new BusinessException(404, "行程不存在");
        }
        return trip;
    }

    @Override
    public List<Trip> getTripsByUserId(Long userId) {
        // 未登录/无 user_id 时绝不返回任何个人行程，避免个人数据泄露
        if (userId == null) return java.util.Collections.emptyList();
        List<Trip> trips = tripMapper.findByUserId(userId);
        fillCoverImages(trips);
        return trips;
    }

    /**
     * trips 表本身没有图片字段：从行程 planData 中取第一个有图的景点作为卡片封面
     */
    private void fillCoverImages(List<Trip> trips) {
        if (trips == null || trips.isEmpty()) return;
        Map<Long, Spot> spotCache = new HashMap<>();
        for (Trip trip : trips) {
            try {
                if (trip.getPlanData() == null || trip.getPlanData().isBlank()) continue;
                JsonNode days = objectMapper.readTree(trip.getPlanData());
                if (!days.isArray()) continue;
                findFirst:
                for (JsonNode day : days) {
                    JsonNode spots = day.path("spots");
                    if (!spots.isArray()) continue;
                    for (JsonNode s : spots) {
                        long spotId = s.path("spot_id").asLong(0);
                        if (spotId <= 0) continue;
                        Spot spot = spotCache.computeIfAbsent(spotId, spotMapper::findById);
                        if (spot == null || spot.getImages() == null || spot.getImages().isBlank()) continue;
                        JsonNode imgs = objectMapper.readTree(spot.getImages());
                        if (imgs.isArray() && imgs.size() > 0) {
                            trip.setCoverImage(imgs.get(0).asText());
                            break findFirst;
                        }
                    }
                }
            } catch (Exception e) {
                log.debug("解析行程封面失败 tripId={}: {}", trip.getId(), e.getMessage());
            }
        }
    }

    @Override
    @Transactional
    public Trip updateTrip(Long userId, Long tripId, Trip trip) {
        Trip existing = tripMapper.findById(tripId);
        if (existing == null) {
            throw new BusinessException(404, "行程不存在");
        }
        if (!existing.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权修改他人行程");
        }
        trip.setId(tripId);
        tripMapper.update(trip);
        return tripMapper.findById(tripId);
    }

    @Override
    @Transactional
    public void deleteTrip(Long userId, Long tripId) {
        Trip trip = tripMapper.findById(tripId);
        if (trip == null) {
            throw new BusinessException(404, "行程不存在");
        }
        if (!trip.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权删除他人行程");
        }
        tripMapper.deleteById(tripId);
    }

    @Override
    @Transactional
    public Trip publishTrip(Long userId, Long tripId) {
        Trip trip = tripMapper.findById(tripId);
        if (trip == null) throw new BusinessException(404, "行程不存在");
        if (!trip.getUserId().equals(userId)) throw new BusinessException(403, "无权发布他人行程");
        trip.setStatus("PUBLISHED");
        tripMapper.update(trip);
        return tripMapper.findById(tripId);
    }

    @Override
    public PageResult<Trip> getPublishedTrips(int pageNum, int pageSize) {
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.max(1, Math.min(pageSize, 50));
        long total = tripMapper.countPublished();
        List<Trip> trips = tripMapper.findPublished(safeSize, (safePage - 1) * safeSize);
        fillCoverImages(trips);
        return new PageResult<>(total, trips, safePage, safeSize);
    }

    @Override
    public Trip getPublishedTripById(Long id) {
        Trip trip = tripMapper.findPublishedById(id);
        if (trip == null) throw new BusinessException(404, "公开行程不存在或尚未发布");
        return trip;
    }

    @Override
    @Transactional
    public Trip copyTrip(Long userId, Long tripId) {
        if (userId == null) throw new BusinessException(401, "请先登录后再复制行程");
        Trip source = tripMapper.findById(tripId);
        if (source == null) throw new BusinessException(404, "行程不存在");
        Trip copy = new Trip();
        copy.setUserId(userId);
        copy.setTitle(source.getTitle() + "（复制）");
        copy.setStartDate(source.getStartDate());
        copy.setDays(source.getDays());
        copy.setPlanData(source.getPlanData());
        copy.setBudgetTotal(source.getBudgetTotal());
        copy.setBudgetDetail(source.getBudgetDetail());
        copy.setWeatherData(source.getWeatherData());
        copy.setStatus("DRAFT");
        copy.setParentTripId(source.getId());
        tripMapper.insert(copy);
        return tripMapper.findById(copy.getId());
    }

    // ═══════════════════════════════════════════
    // 私有辅助方法
    // ═══════════════════════════════════════════

    /**
     * 构建行程生成 Prompt
     */
    private String buildTripGeneratePrompt(TripGenerateDTO dto, String spotSummary, String userPrefs) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一位专业的旅行规划师，请根据以下信息生成一份详细的旅行行程。\n\n");

        sb.append("## 旅行要求\n");
        sb.append("- 出行天数：").append(dto.getDays()).append("天\n");
        if (dto.getTotalBudget() != null) {
            sb.append("- 总预算：").append(dto.getTotalBudget()).append("元\n");
        }
        if (dto.getPeopleCount() != null) {
            sb.append("- 出行人数：").append(dto.getPeopleCount()).append("人\n");
        }
        if (dto.getPreferences() != null && !dto.getPreferences().isBlank()) {
            sb.append("- 偏好要求：").append(dto.getPreferences()).append("\n");
        }
        if (dto.getStyle() != null && !dto.getStyle().isBlank()) {
            if ("relaxed".equals(dto.getStyle())) {
                sb.append("- 行程风格：悠闲版 — 每天安排 2-3 个精选景点，留出充足的休息和自由探索时间\n");
            } else {
                sb.append("- 行程风格：紧凑版 — 每天安排 4-5 个景点，充分利用时间，行程丰富\n");
            }
        }

        // 注入用户偏好
        if (userPrefs != null && !userPrefs.isBlank()) {
            sb.append("\n## 用户历史偏好\n").append(userPrefs).append("\n");
        }

        sb.append("\n## 可选景点\n").append(spotSummary).append("\n");

        sb.append("""
                ## 输出要求
                请严格按照以下 JSON 格式输出，不要输出其他内容：

                ```json
                {
                  "title": "行程标题（如：3天北京文化之旅）",
                  "planData": [
                    {
                      "title": "第X天主题",
                      "spots": [
                        {
                          "spot_id": 1,
                          "spot_name": "景点名称",
                          "arrival": "09:00",
                          "departure": "11:00",
                          "note": "游览提示",
                          "meal_suggestions": "午餐建议"
                        }
                      ],
                      "accommodation_area": "住宿区域建议"
                    }
                  ],
                  "budgetDetail": {
                    "accommodation": { "amount": 1000, "percent": 30, "tip": "住宿建议" },
                    "transport": { "amount": 500, "percent": 15, "tip": "交通建议" },
                    "food": { "amount": 800, "percent": 25, "tip": "餐饮建议" },
                    "tickets": { "amount": 400, "percent": 15, "tip": "门票建议" },
                    "shopping": { "amount": 200, "percent": 10, "tip": "购物建议" },
                    "other": { "amount": 100, "percent": 5, "tip": "其他建议" }
                  }
                }
                ```

                注意事项：
                1. spot_id 必须使用上面提供的景点 ID，不要编造
                2. 每天安排 3-5 个景点，时间要合理
                3. 预算分配要合理，各项总和等于总预算
                4. 请确保输出合法的 JSON 格式
                """);

        return sb.toString();
    }

    /**
     * 从 AI 响应中提取 JSON 字符串
     */
    private String extractJson(String text) {
        // 尝试提取 ```json ... ``` 代码块中的内容
        int start = text.indexOf("```json");
        if (start != -1) {
            start = text.indexOf("\n", start) + 1;
            int end = text.indexOf("```", start);
            if (end != -1) {
                return text.substring(start, end).trim();
            }
            // 代码块未闭合（AI 响应被截断），取到最后
            return repairTruncatedJson(text.substring(start).trim());
        }
        // 尝试提取 { ... } 格式的 JSON
        start = text.indexOf("{");
        if (start != -1) {
            int end = text.lastIndexOf("}");
            if (end != -1 && end > start) {
                return text.substring(start, end + 1);
            }
            // 没有找到闭合的 }，说明 JSON 被截断了
            return repairTruncatedJson(text.substring(start));
        }
        return text;
    }

    /**
     * 尝试修复被截断的 JSON（自动补全缺失的闭合括号）
     */
    private String repairTruncatedJson(String json) {
        // 统计未闭合的括号
        int braceCount = 0;   // {}
        int bracketCount = 0; // []
        boolean inString = false;
        boolean escaped = false;

        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escaped) {
                escaped = false;
                continue;
            }
            if (c == '\\' && inString) {
                escaped = true;
                continue;
            }
            if (c == '"') {
                inString = !inString;
                continue;
            }
            if (inString) continue;
            if (c == '{') braceCount++;
            else if (c == '}') braceCount--;
            else if (c == '[') bracketCount++;
            else if (c == ']') bracketCount--;
        }

        // 如果在字符串中间被截断，先闭合字符串
        if (inString) {
            json += "\"";
        }

        // 移除尾部不完整的值（如截断在逗号或冒号之后）
        json = json.replaceAll("[,：:][\\s]*$", "");

        // 补全缺失的闭合括号
        StringBuilder repaired = new StringBuilder(json);
        for (int i = 0; i < bracketCount; i++) {
            repaired.append("]");
        }
        for (int i = 0; i < braceCount; i++) {
            repaired.append("}");
        }

        String result = repaired.toString();
        log.warn("AI 响应 JSON 被截断，已自动修复（补全了 {} 个花括号、{} 个方括号）", braceCount, bracketCount);
        return result;
    }

    @Override
    public SseEmitter adjustTrip(Long userId, Long tripId, String instruction) {
        SseEmitter emitter = new SseEmitter(300000L); // 5分钟超时

        // 验证行程归属
        Trip trip = tripMapper.findById(tripId);
        if (trip == null) {
            sendSseError(emitter, "行程不存在");
            return emitter;
        }
        if (!trip.getUserId().equals(userId)) {
            sendSseError(emitter, "无权修改他人行程");
            return emitter;
        }

        // 构建微调 Prompt
        String prompt = buildAdjustPrompt(trip, instruction);
        log.info("行程微调开始(流式), tripId={}, Prompt长度={}", tripId, prompt.length());

        // 使用流式调用，实时推送内容 + 收集完整响应
        deepSeekService.streamReasoningWithCollect(prompt, emitter,
                // onChunk: 实时推送增量内容给前端
                content -> {
                    try {
                        String json = objectMapper.writeValueAsString(
                                Map.of("type", "content", "text", content));
                        emitter.send(SseEmitter.event().data(json));
                    } catch (Exception e) {
                        log.warn("推送内容失败", e);
                    }
                },
                // onComplete: 流完成后解析并更新行程
                fullContent -> {
                    try {
                        log.info("行程微调流完成, tripId={}, 响应长度={}", tripId, fullContent.length());

                        if (fullContent.isEmpty()) {
                            sendSseError(emitter, "AI 返回为空");
                            return;
                        }

                        // 解析 JSON（带截断修复）
                        String jsonStr = extractJson(fullContent);
                        Map<String, Object> result;
                        try {
                            result = objectMapper.readValue(jsonStr, new TypeReference<>() {});
                        } catch (Exception jsonEx) {
                            log.error("JSON 解析失败, tripId={}, 提取的JSON长度={}", tripId, jsonStr.length(), jsonEx);
                            sendSseError(emitter, "AI 返回的行程数据格式异常，请重试或简化调整要求");
                            return;
                        }

                        // 创建新版本行程（不是原地修改）
                        Trip newVersion = new Trip();
                        newVersion.setUserId(trip.getUserId());
                        newVersion.setTitle(trip.getTitle());
                        newVersion.setDays(trip.getDays());
                        newVersion.setBudgetTotal(trip.getBudgetTotal());
                        newVersion.setStartDate(trip.getStartDate());
                        newVersion.setPlanData(trip.getPlanData());
                        newVersion.setBudgetDetail(trip.getBudgetDetail());
                        newVersion.setWeatherData(trip.getWeatherData());
                        newVersion.setStatus("DRAFT");
                        newVersion.setParentTripId(tripId);
                        newVersion.setConversationId(trip.getConversationId());
                        newVersion.setAdjustInstruction(instruction);

                        // 应用 AI 调整结果（含景点 ID 校验）
                        if (result.containsKey("planData")) {
                            Object planDataObj = result.get("planData");
                            planDataObj = validateAndFixSpotIds(planDataObj);
                            newVersion.setPlanData(objectMapper.writeValueAsString(planDataObj));
                        }
                        if (result.containsKey("budgetDetail")) {
                            newVersion.setBudgetDetail(objectMapper.writeValueAsString(result.get("budgetDetail")));
                        }
                        if (result.containsKey("title")) {
                            newVersion.setTitle((String) result.get("title"));
                        }
                        if (result.containsKey("startDate")) {
                            try {
                                String startDateStr = (String) result.get("startDate");
                                if (startDateStr != null && !startDateStr.isEmpty()) {
                                    newVersion.setStartDate(java.time.LocalDate.parse(startDateStr));
                                }
                            } catch (Exception e) {
                                log.warn("解析出发日期失败: {}", result.get("startDate"), e);
                            }
                        }

                        // 保存新版本
                        tripMapper.insert(newVersion);
                        log.info("行程新版本已创建, originalTripId={}, newTripId={}", tripId, newVersion.getId());

                        // 发送成功结果（返回新版本trip）
                        Map<String, Object> response = new java.util.HashMap<>();
                        response.put("type", "result");
                        response.put("status", "success");
                        response.put("tripId", newVersion.getId());
                        response.put("planData", newVersion.getPlanData() != null ? objectMapper.readValue(newVersion.getPlanData(), Object.class) : null);
                        response.put("budgetDetail", newVersion.getBudgetDetail() != null ? objectMapper.readValue(newVersion.getBudgetDetail(), Object.class) : null);
                        response.put("title", newVersion.getTitle());
                        response.put("startDate", newVersion.getStartDate() != null ? newVersion.getStartDate().toString() : null);

                        emitter.send(SseEmitter.event().data(objectMapper.writeValueAsString(response)));
                        emitter.complete();

                    } catch (Exception e) {
                        log.error("行程微调完成处理失败, tripId={}", tripId, e);
                        String userMsg = "行程调整失败，请重试";
                        if (e.getMessage() != null && e.getMessage().contains("Unexpected")) {
                            userMsg = "AI 返回的行程数据格式异常，请重试或简化调整要求";
                        }
                        sendSseError(emitter, userMsg);
                    }
                }
        );

        return emitter;
    }

    @Override
    public List<Trip> getTripVersions(Long userId, Long tripId) {
        Trip root = tripMapper.findById(tripId);
        if (root == null) {
            throw new BusinessException(404, "行程不存在");
        }
        if (root.getUserId() == null || !root.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权查看他人行程版本");
        }
        List<Trip> versions = new ArrayList<>();
        // 获取当前trip的所有子版本
        List<Trip> children = tripMapper.findByParentId(tripId);
        for (Trip child : children) {
            versions.add(child);
            // 递归获取孙子版本
            versions.addAll(getTripVersions(userId, child.getId()));
        }
        return versions;
    }

    private void sendSseError(SseEmitter emitter, String message) {
        try {
            String json = objectMapper.writeValueAsString(Map.of("type", "error", "message", message));
            emitter.send(SseEmitter.event().data(json));
            emitter.complete();
        } catch (Exception e) {
            try {
                emitter.completeWithError(e);
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * 构建行程微调 Prompt
     */
    private String buildAdjustPrompt(Trip trip, String instruction) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一位专业的旅行规划师，请根据用户的修改要求调整行程。\n\n");

        sb.append("## 当前行程信息\n");
        sb.append("- 标题：").append(trip.getTitle()).append("\n");
        sb.append("- 天数：").append(trip.getDays()).append("天\n");
        if (trip.getStartDate() != null) {
            sb.append("- 出发日期：").append(trip.getStartDate()).append("\n");
        }
        if (trip.getBudgetTotal() != null) {
            sb.append("- 总预算：").append(trip.getBudgetTotal()).append("元\n");
        }

        // 用可读摘要代替原始 JSON，节省 token
        if (trip.getPlanData() != null) {
            sb.append("\n## 当前行程安排\n");
            sb.append(summarizePlanData(trip.getPlanData()));
            sb.append("\n");
        }
        if (trip.getBudgetDetail() != null) {
            sb.append("\n## 当前预算分配\n");
            sb.append(trip.getBudgetDetail()).append("\n");
        }

        // 提供可用景点列表，避免 AI 编造景点 ID
        sb.append("\n## 可用景点列表\n");
        List<Spot> allSpots = spotMapper.findHotSpots(50);
        for (Spot s : allSpots) {
            sb.append(String.format("- ID:%d %s（%s·%s）评分:%s\n",
                    s.getId(), s.getName(), s.getProvince(), s.getCity(), s.getRating()));
        }

        sb.append("\n## 用户修改要求\n").append(instruction).append("\n");

        sb.append("""
                ## 输出要求
                请严格按照以下 JSON 格式输出修改后的完整行程，不要输出其他内容：

                ```json
                {
                  "title": "行程标题",
                  "startDate": "YYYY-MM-DD",
                  "planData": [
                    {
                      "title": "第X天主题",
                      "spots": [
                        {
                          "spot_id": 1,
                          "spot_name": "景点名称",
                          "arrival": "09:00",
                          "departure": "11:00",
                          "note": "游览攻略和小贴士",
                          "meal_suggestions": "附近美食推荐"
                        }
                      ],
                      "accommodation_area": "住宿区域建议"
                    }
                  ],
                  "budgetDetail": {
                    "accommodation": { "amount": 1000, "percent": 30, "tip": "住宿建议" },
                    "transport": { "amount": 500, "percent": 15, "tip": "交通建议" },
                    "food": { "amount": 800, "percent": 25, "tip": "餐饮建议" },
                    "tickets": { "amount": 400, "percent": 15, "tip": "门票建议" },
                    "shopping": { "amount": 200, "percent": 10, "tip": "购物建议" },
                    "other": { "amount": 100, "percent": 5, "tip": "其他建议" }
                  }
                }
                ```

                注意：
                1. 请根据用户要求进行调整，保持其他部分不变
                2. 如果用户要求修改出发日期，请在 startDate 字段返回新的日期（格式：YYYY-MM-DD）
                3. 如果用户没有要求修改日期，保持原日期不变
                4. spot_id 必须使用上面提供的景点 ID，不要编造
                5. 每个景点必须包含 note（游览攻略/小贴士）和 meal_suggestions（附近美食推荐）字段，内容要实用具体
                6. 输出完整的 JSON，不要省略，不要输出 markdown 代码块标记
                7. 确保输出合法的 JSON 格式
                """);

        return sb.toString();
    }

    /**
     * 将 planData JSON 摘要为可读文本，节省 prompt token
     */
    private String summarizePlanData(String planData) {
        try {
            List<Map<String, Object>> days = objectMapper.readValue(planData, new TypeReference<>() {});
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < days.size(); i++) {
                Map<String, Object> day = days.get(i);
                sb.append(String.format("第%d天：%s\n", i + 1, day.getOrDefault("title", "")));
                Object spotsObj = day.get("spots");
                if (spotsObj instanceof List<?> spots) {
                    for (Object spotObj : spots) {
                        if (spotObj instanceof Map<?, ?>) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> spot = (Map<String, Object>) spotObj;
                            String notePart = spot.containsKey("note") ? " | 提示:" + spot.get("note") : "";
                            String mealPart = spot.containsKey("meal_suggestions") ? " | 美食:" + spot.get("meal_suggestions") : "";
                            sb.append(String.format("  - [%s-%s] %s (ID:%s)%s%s\n",
                                    spot.getOrDefault("arrival", ""),
                                    spot.getOrDefault("departure", ""),
                                    spot.getOrDefault("spot_name", ""),
                                    spot.getOrDefault("spot_id", ""),
                                    notePart, mealPart));
                        }
                    }
                }
                if (day.containsKey("accommodation_area")) {
                    sb.append("  住宿：").append(day.get("accommodation_area")).append("\n");
                }
            }
            return sb.toString();
        } catch (Exception e) {
            // 解析失败时回退到原始 JSON
            log.warn("planData 摘要失败，使用原始数据", e);
            return planData;
        }
    }

    /**
     * 校验 planData 中的景点 ID，将无效 ID 替换为 0（标记为"未知景点"）
     * 防止前端加载时因 AI 编造的景点 ID 报"景点不存在"错误
     */
    private Object validateAndFixSpotIds(Object planDataObj) {
        try {
            // 获取所有有效景点 ID
            List<Long> validIds = spotMapper.findHotSpots(200)
                    .stream().map(Spot::getId).collect(Collectors.toList());

            if (planDataObj instanceof List<?> days) {
                for (Object dayObj : days) {
                    if (dayObj instanceof Map<?, ?> day) {
                        Object spotsObj = day.get("spots");
                        if (spotsObj instanceof List<?> spots) {
                            for (Object spotObj : spots) {
                                if (spotObj instanceof Map<?, ?> spot) {
                                    Object idObj = spot.get("spot_id");
                                    if (idObj != null) {
                                        Long spotId = Long.valueOf(idObj.toString());
                                        if (!validIds.contains(spotId)) {
                                            log.warn("AI 返回了无效的景点ID: {}，已置为 0", spotId);
                                            ((Map<String, Object>) spot).put("spot_id", 0);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("景点ID校验失败，跳过校验", e);
        }
        return planDataObj;
    }
}