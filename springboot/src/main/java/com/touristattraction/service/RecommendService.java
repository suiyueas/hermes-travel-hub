package com.touristattraction.service;

import com.touristattraction.entity.dto.RecommendChatDTO;
import com.touristattraction.entity.dto.SpotQueryDTO;
import com.touristattraction.entity.vo.SpotVO;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

/**
 * 推荐服务接口
 */
public interface RecommendService {

    /**
     * 对话式推荐（SSE 流式）
     */
    SseEmitter chatRecommend(RecommendChatDTO dto, Long userId);

    /**
     * 结构化推荐
     */
    List<SpotVO> structuredRecommend(SpotQueryDTO query);

    /**
     * 画像推荐（猜你喜欢）
     */
    List<SpotVO> profileRecommend(Long userId, Integer limit);

    /**
     * 获取推荐理由
     */
    List<String> getRecommendReasons(Long userId, Long spotId);

    /**
     * 提交推荐反馈
     */
    void submitFeedback(Long userId, Long spotId, String reason);

    /**
     * 协同过滤推荐
     *
     * @param userId 用户ID
     * @param limit 推荐数量
     * @param type 推荐类型: user, item, hybrid
     * @return 推荐的景点ID列表
     */
    List<Long> collaborativeRecommend(Long userId, int limit, String type);
}
