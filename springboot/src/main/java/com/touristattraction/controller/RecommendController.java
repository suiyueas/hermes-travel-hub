package com.touristattraction.controller;

import com.touristattraction.entity.dto.RecommendChatDTO;
import com.touristattraction.entity.dto.SpotQueryDTO;
import com.touristattraction.entity.vo.SpotVO;
import com.touristattraction.service.RecommendService;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

/**
 * 推荐控制器
 */
@RestController
@RequestMapping("/api/recommend")
@RequiredArgsConstructor
public class RecommendController {

    private final RecommendService recommendService;

    /**
     * 对话式推荐（SSE 流式）
     */
    @PostMapping("/chat")
    public SseEmitter chatRecommend(@RequestBody RecommendChatDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        return recommendService.chatRecommend(dto, userId);
    }

    /**
     * 结构化推荐
     */
    @PostMapping("/structured")
    public Result<List<SpotVO>> structuredRecommend(@RequestBody SpotQueryDTO query) {
        return Result.success(recommendService.structuredRecommend(query));
    }

    /**
     * 画像推荐（猜你喜欢）
     */
    @GetMapping("/profile")
    public Result<List<SpotVO>> profileRecommend(@RequestParam(defaultValue = "10") Integer limit) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(recommendService.profileRecommend(userId, limit));
    }

    /**
     * 获取推荐理由
     */
    @GetMapping("/reasons")
    public Result<List<String>> getRecommendReasons(@RequestParam Long spotId) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(recommendService.getRecommendReasons(userId, spotId));
    }

    /**
     * 提交推荐反馈（不感兴趣）
     */
    @PostMapping("/feedback")
    public Result<Void> submitFeedback(@RequestBody Map<String, Object> body) {
        Long userId = SecurityUtil.getCurrentUserId();
        Long spotId = Long.valueOf(body.get("spotId").toString());
        String reason = (String) body.get("reason");
        recommendService.submitFeedback(userId, spotId, reason);
        return Result.success();
    }
}
