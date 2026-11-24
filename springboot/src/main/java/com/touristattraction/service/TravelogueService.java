package com.touristattraction.service;

import com.touristattraction.entity.Travelogue;
import com.touristattraction.entity.dto.TravelogueGenerateDTO;
import com.touristattraction.entity.vo.TravelogueVO;
import com.touristattraction.system.domain.PageResult;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

/**
 * 游记服务接口
 */
public interface TravelogueService {

    Travelogue generateTravelogue(Long userId, TravelogueGenerateDTO dto);

    TravelogueVO createTravelogue(Long userId, Travelogue travelogue);

    TravelogueVO getTravelogueById(Long id);

    List<TravelogueVO> getTraveloguesByUserId(Long userId);

    PageResult<TravelogueVO> getPublishedTravelogues(Integer pageNum, Integer pageSize);

    PageResult<TravelogueVO> getPublishedTraveloguesByStyle(String style, Integer pageNum, Integer pageSize);

    void submitForReview(Long userId, Long id);

    Travelogue updateTravelogue(Long userId, Long id, Travelogue travelogue);

    void deleteTravelogue(Long userId, Long id);

    /**
     * 注入记忆点（SSE 流式）
     */
    SseEmitter injectMemory(Long id, Map<String, String> body);

    /**
     * AI 改写选中文本（SSE 流式）
     */
    SseEmitter rewriteText(Long id, Map<String, String> body);
}
