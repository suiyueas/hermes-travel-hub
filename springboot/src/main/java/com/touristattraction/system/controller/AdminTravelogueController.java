package com.touristattraction.system.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.entity.Travelogue;
import com.touristattraction.entity.vo.TravelogueVO;
import com.touristattraction.mapper.SpotMapper;
import com.touristattraction.mapper.TravelogueMapper;
import com.touristattraction.service.RagService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 管理端 — 游记审核
 */
@RestController
@RequestMapping("/api/admin/travelogues")
@RequiredArgsConstructor
public class AdminTravelogueController {

    private final TravelogueMapper travelogueMapper;
    private final SpotMapper spotMapper;
    private final RagService ragService;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    // ========== 敏感词库（简化版，可扩展） ==========
    private static final List<String> SENSITIVE_WORDS = Arrays.asList(
            "赌博", "色情", "毒品", "诈骗", "传销", "暴力", "枪支", "代购", "刷单",
            "色情服务", "成人用品", "假证", "发票", "洗钱", "裸聊", "约炮", "一夜情", "代孕"
    );

    /**
     * 审核统计看板
     */
    @GetMapping("/stats")
    public Result<Map<String, Long>> getStats() {
        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("pending", travelogueMapper.countByStatus("PENDING") + travelogueMapper.countByStatus("DRAFT"));
        stats.put("reviewing", travelogueMapper.countByStatus("REVIEWING"));
        stats.put("published", travelogueMapper.countByStatus("PUBLISHED"));
        stats.put("rejected", travelogueMapper.countByStatus("REJECTED"));
        stats.put("total", travelogueMapper.countAll());
        return Result.success(stats);
    }

    /**
     * 多条件筛选列表（支持分页）
     */
    @GetMapping
    public Result<PageResult<TravelogueVO>> listTravelogues(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) Long spotId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize) {

        int offset = (pageNum - 1) * pageSize;
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        LocalDateTime start = (startDate != null && !startDate.isEmpty())
                ? LocalDateTime.parse(startDate + " 00:00:00", fmt) : null;
        LocalDateTime end = (endDate != null && !endDate.isEmpty())
                ? LocalDateTime.parse(endDate + " 23:59:59", fmt) : null;

        long total = travelogueMapper.countByConditions(status, keyword, start, end, tag, spotId);
        List<Travelogue> list = travelogueMapper.findByConditions(status, keyword, start, end, tag, spotId, offset, pageSize);
        List<TravelogueVO> voList = list.stream().map(this::toVO).collect(Collectors.toList());

        return Result.success(new PageResult<>(total, voList, pageNum, pageSize));
    }

    /**
     * 获取单篇游记详情（含审核辅助信息）
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> getDetail(@PathVariable Long id) {
        Travelogue t = travelogueMapper.findById(id);
        if (t == null) return Result.error(404, "游记不存在");
        TravelogueVO vo = toVO(t);

        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("travelogue", vo);
        detail.put("audit", buildAuditInfo(t));
        return Result.success(detail);
    }

    /**
     * 通过审核
     */
    @PutMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id) {
        Travelogue t = travelogueMapper.findById(id);
        if (t == null) return Result.error(404, "游记不存在");
        travelogueMapper.updateStatus(id, "PUBLISHED");
        ragService.syncEntity("travelogue", id);
        return Result.success();
    }

    /**
     * 驳回审核（含驳回原因）
     */
    @PutMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Travelogue t = travelogueMapper.findById(id);
        if (t == null) return Result.error(404, "游记不存在");
        travelogueMapper.updateStatus(id, "REJECTED");
        ragService.syncEntity("travelogue", id);
        return Result.success();
    }

    /**
     * 标记待定（重新进入审核队列）
     */
    @PutMapping("/{id}/pending")
    public Result<Void> markPending(@PathVariable Long id) {
        Travelogue t = travelogueMapper.findById(id);
        if (t == null) return Result.error(404, "游记不存在");
        travelogueMapper.updateStatus(id, "PENDING");
        ragService.syncEntity("travelogue", id);
        return Result.success();
    }

    /**
     * 批量审核操作
     */
    @PostMapping("/batch")
    public Result<Void> batchAction(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Number> idNums = (List<Number>) body.get("ids");
        if (idNums == null || idNums.isEmpty()) return Result.error(400, "请选择游记");
        List<Long> ids = idNums.stream().map(Number::longValue).collect(Collectors.toList());
        String action = (String) body.get("action");

        switch (action) {
            case "approve" -> travelogueMapper.batchUpdateStatus(ids, "PUBLISHED");
            case "reject" -> travelogueMapper.batchUpdateStatus(ids, "REJECTED");
            case "pending" -> travelogueMapper.batchUpdateStatus(ids, "PENDING");
            case "delete" -> travelogueMapper.batchDeleteByIds(ids);
            default -> { return Result.error(400, "无效操作"); }
        }
        ids.forEach(id -> ragService.syncEntity("travelogue", id));
        return Result.success();
    }

    /**
     * 删除游记
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteTravelogue(@PathVariable Long id) {
        Travelogue travelogue = travelogueMapper.findById(id);
        if (travelogue == null) return Result.error(404, "游记不存在");
        travelogueMapper.deleteById(id);
        ragService.syncEntity("travelogue", id);
        return Result.success();
    }

    /**
     * 旧版状态更新接口（兼容）
     */
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Travelogue travelogue = travelogueMapper.findById(id);
        if (travelogue == null) return Result.error(404, "游记不存在");
        Integer status = (Integer) body.get("status");
        String dbStatus;
        if (status != null && status == 1) dbStatus = "PUBLISHED";
        else if (status != null && status == 2) dbStatus = "REJECTED";
        else return Result.error(400, "无效的状态值");
        travelogueMapper.updateStatus(id, dbStatus);
        ragService.syncEntity("travelogue", id);
        return Result.success();
    }

    // ========== 智能审核辅助 ==========

    private Map<String, Object> buildAuditInfo(Travelogue t) {
        Map<String, Object> audit = new LinkedHashMap<>();

        // 1. 敏感词检测
        List<String> sensitiveFound = new ArrayList<>();
        String content = (t.getTitle() != null ? t.getTitle() : "")
                + (t.getContent() != null ? stripHtml(t.getContent()) : "");
        for (String word : SENSITIVE_WORDS) {
            if (content.contains(word)) {
                sensitiveFound.add(word);
            }
        }
        audit.put("sensitiveWords", sensitiveFound);
        audit.put("hasSensitiveWords", !sensitiveFound.isEmpty());

        // 2. 相似度检测（标题相似）
        List<Map<String, Object>> similarTravelogues = new ArrayList<>();
        if (t.getTitle() != null && t.getTitle().length() >= 4) {
            String sub = t.getTitle().substring(0, Math.min(t.getTitle().length(), 8));
            List<Travelogue> similar = travelogueMapper.findSimilarByTitle(sub, t.getId(), 5);
            for (Travelogue s : similar) {
                double similarity = calcSimilarity(t.getTitle(), s.getTitle());
                if (similarity > 0.4) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", s.getId());
                    item.put("title", s.getTitle());
                    item.put("similarity", Math.round(similarity * 100));
                    similarTravelogues.add(item);
                }
            }
        }
        audit.put("similarTravelogues", similarTravelogues);
        audit.put("hasHighSimilarity", similarTravelogues.stream().anyMatch(m -> (Integer) m.get("similarity") > 70));

        // 3. 关联景点有效性检查
        List<String> invalidSpots = new ArrayList<>();
        if (t.getRelatedSpotIds() != null && !t.getRelatedSpotIds().isEmpty()) {
            try {
                List<Long> spotIds = objectMapper.readValue(t.getRelatedSpotIds(), new TypeReference<List<Long>>() {});
                for (Long spotId : spotIds) {
                    if (spotMapper.findById(spotId) == null) {
                        invalidSpots.add("景点#" + spotId);
                    }
                }
            } catch (Exception ignored) {}
        }
        audit.put("invalidSpots", invalidSpots);
        audit.put("hasInvalidSpots", !invalidSpots.isEmpty());

        // 4. 图片合规检查
        List<String> imageWarnings = new ArrayList<>();
        if (t.getImages() == null || t.getImages().isEmpty() || "[]".equals(t.getImages())) {
            imageWarnings.add("游记无配图");
        }
        audit.put("imageWarnings", imageWarnings);
        audit.put("hasImageWarnings", !imageWarnings.isEmpty());

        // 5. 综合风险等级
        int riskScore = 0;
        if (!sensitiveFound.isEmpty()) riskScore += 3;
        if (similarTravelogues.stream().anyMatch(m -> (Integer) m.get("similarity") > 70)) riskScore += 2;
        if (!invalidSpots.isEmpty()) riskScore += 1;
        audit.put("riskLevel", riskScore >= 3 ? "HIGH" : riskScore >= 1 ? "MEDIUM" : "LOW");

        return audit;
    }

    /** 简单 Jaccard 相似度 */
    private double calcSimilarity(String a, String b) {
        if (a == null || b == null) return 0;
        Set<Character> setA = new HashSet<>();
        Set<Character> setB = new HashSet<>();
        for (char c : a.toCharArray()) setA.add(c);
        for (char c : b.toCharArray()) setB.add(c);
        Set<Character> intersection = new HashSet<>(setA);
        intersection.retainAll(setB);
        Set<Character> union = new HashSet<>(setA);
        union.addAll(setB);
        return union.isEmpty() ? 0 : (double) intersection.size() / union.size();
    }

    private String stripHtml(String html) {
        return html.replaceAll("<[^>]*>", "");
    }

    // ========== VO 转换 ==========

    private TravelogueVO toVO(Travelogue t) {
        TravelogueVO vo = new TravelogueVO();
        BeanUtils.copyProperties(t, vo);
        if (t.getImages() != null && !t.getImages().isEmpty()) {
            try {
                vo.setImages(objectMapper.readValue(t.getImages(), new TypeReference<List<String>>() {}));
            } catch (Exception e) {
                vo.setImages(Collections.emptyList());
            }
        } else {
            vo.setImages(Collections.emptyList());
        }
        if (t.getAuthorName() != null) {
            vo.setUsername(t.getAuthorName());
        }
        return vo;
    }
}
