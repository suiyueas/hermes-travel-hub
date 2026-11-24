package com.touristattraction.controller;

import com.touristattraction.entity.Travelogue;
import com.touristattraction.entity.dto.TravelogueGenerateDTO;
import com.touristattraction.entity.vo.TravelogueVO;
import com.touristattraction.service.DeepSeekService;
import com.touristattraction.service.TravelogueService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.SecurityUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/travelogue")
@RequiredArgsConstructor
public class TravelogueController {

    private final TravelogueService travelogueService;
    private final DeepSeekService deepSeekService;

    @PostMapping("/generate")
    public SseEmitter generateTravelogue(@Valid @RequestBody TravelogueGenerateDTO dto) {
        SseEmitter emitter = new SseEmitter(120000L);

        try {
            StringBuilder promptBuilder = new StringBuilder();
            promptBuilder.append("请根据以下信息生成一篇旅游游记：\n");
            promptBuilder.append("景点数量：").append(dto.getSpotIds() != null ? dto.getSpotIds().size() : 0).append("个\n");

            if (dto.getStyle() != null && !dto.getStyle().isEmpty()) {
                promptBuilder.append("风格：").append(dto.getStyle()).append("\n");
            }

            int wordCount = dto.getWordCount() != null ? dto.getWordCount() : 800;
            promptBuilder.append("目标字数：").append(wordCount).append("字\n");

            promptBuilder.append("\n请生成一篇生动有趣的游记，要求：\n");
            promptBuilder.append("1. 有明确的开头、经过和结尾\n");
            promptBuilder.append("2. 融入当地文化和特色体验\n");
            promptBuilder.append("3. 适当使用修辞手法增加文采\n");
            promptBuilder.append("4. 包含实用的旅行小贴士\n");

            String prompt = promptBuilder.toString();

            deepSeekService.streamChat(prompt, emitter);
        } catch (Exception e) {
            log.error("生成游记失败: {}", e.getMessage());
            emitter.completeWithError(e);
        }

        return emitter;
    }

    @PostMapping
    public Result<TravelogueVO> createTravelogue(@RequestBody Travelogue travelogue) {
        return Result.success(travelogueService.createTravelogue(SecurityUtil.getCurrentUserId(), travelogue));
    }

    @GetMapping("/{id}")
    public Result<TravelogueVO> getTravelogue(@PathVariable Long id) {
        return Result.success(travelogueService.getTravelogueById(id));
    }

    @GetMapping("/my")
    public Result<List<TravelogueVO>> getMyTravelogues() {
        return Result.success(travelogueService.getTraveloguesByUserId(SecurityUtil.getCurrentUserId()));
    }

    @GetMapping("/published")
    public Result<PageResult<TravelogueVO>> getPublished(
            @RequestParam(required = false) String style,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        if (style != null && !style.isEmpty()) {
            return Result.success(travelogueService.getPublishedTraveloguesByStyle(style, pageNum, pageSize));
        }
        return Result.success(travelogueService.getPublishedTravelogues(pageNum, pageSize));
    }

    @PostMapping("/{id}/submit")
    public Result<Void> submitForReview(@PathVariable Long id) {
        travelogueService.submitForReview(SecurityUtil.getCurrentUserId(), id);
        return Result.success();
    }

    @PutMapping("/{id}")
    public Result<Travelogue> updateTravelogue(@PathVariable Long id, @RequestBody Travelogue travelogue) {
        return Result.success(travelogueService.updateTravelogue(SecurityUtil.getCurrentUserId(), id, travelogue));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteTravelogue(@PathVariable Long id) {
        travelogueService.deleteTravelogue(SecurityUtil.getCurrentUserId(), id);
        return Result.success();
    }

    /**
     * 注入记忆点（SSE 流式）
     */
    @PostMapping("/{id}/inject-memory")
    public SseEmitter injectMemory(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return travelogueService.injectMemory(id, body);
    }

    /**
     * AI 改写选中文本（SSE 流式）
     */
    @PostMapping("/{id}/rewrite")
    public SseEmitter rewriteText(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return travelogueService.rewriteText(id, body);
    }
}