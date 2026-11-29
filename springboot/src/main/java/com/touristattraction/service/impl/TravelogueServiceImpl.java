package com.touristattraction.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.entity.Travelogue;
import com.touristattraction.entity.dto.TravelogueGenerateDTO;
import com.touristattraction.entity.vo.TravelogueVO;
import com.touristattraction.mapper.TravelogueMapper;
import com.touristattraction.service.DeepSeekService;
import com.touristattraction.service.TravelogueService;
import com.touristattraction.service.RagService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.exception.BusinessException;
import com.touristattraction.system.service.MemberService;
import com.touristattraction.system.utils.HtmlSanitizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * 游记服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TravelogueServiceImpl implements TravelogueService {

    private final TravelogueMapper travelogueMapper;
    private final DeepSeekService deepSeekService;
    private final MemberService memberService;
    private final RagService ragService;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    @Transactional
    public TravelogueVO createTravelogue(Long userId, Travelogue travelogue) {
        travelogue.setUserId(userId);
        if (travelogue.getStatus() == null) {
            travelogue.setStatus("DRAFT");
        }
        if (travelogue.getIsAiGenerated() == null) {
            travelogue.setIsAiGenerated(false);
        }
        if (travelogue.getViews() == null) {
            travelogue.setViews(0);
        }
        travelogue.setContent(HtmlSanitizer.rich(travelogue.getContent()));
        travelogueMapper.insert(travelogue);
        return toVO(travelogueMapper.findById(travelogue.getId()));
    }

    @Override
    @Transactional
    public Travelogue generateTravelogue(Long userId, TravelogueGenerateDTO dto) {
        Travelogue travelogue = new Travelogue();
        travelogue.setUserId(userId);
        travelogue.setTitle("AI 生成游记");
        travelogue.setSpotIds(dto.getSpotIds().toString());
        travelogue.setImages(dto.getImages() != null ? dto.getImages().toString() : null);
        travelogue.setStyle(dto.getStyle());
        travelogue.setIsAiGenerated(true);
        travelogue.setStatus("DRAFT");
        travelogueMapper.insert(travelogue);
        return travelogueMapper.findById(travelogue.getId());
    }

    @Override
    public TravelogueVO getTravelogueById(Long id) {
        Travelogue travelogue = travelogueMapper.findById(id);
        if (travelogue == null) {
            throw new BusinessException(404, "游记不存在");
        }
        travelogueMapper.incrementViews(id);
        return toVO(travelogue);
    }

    @Override
    public List<TravelogueVO> getTraveloguesByUserId(Long userId) {
        return travelogueMapper.findByUserId(userId).stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public PageResult<TravelogueVO> getPublishedTravelogues(Integer pageNum, Integer pageSize) {
        int offset = (pageNum - 1) * pageSize;
        long total = travelogueMapper.countPublished();
        List<Travelogue> list = travelogueMapper.findPublished(offset, pageSize);
        List<TravelogueVO> voList = list.stream().map(this::toVO).collect(Collectors.toList());
        return new PageResult<>(total, voList, pageNum, pageSize);
    }

    @Override
    public PageResult<TravelogueVO> getPublishedTraveloguesByStyle(String style, Integer pageNum, Integer pageSize) {
        int offset = (pageNum - 1) * pageSize;
        long total = travelogueMapper.countPublishedByStyle(style);
        List<Travelogue> list = travelogueMapper.findPublishedByStyle(style, offset, pageSize);
        List<TravelogueVO> voList = list.stream().map(this::toVO).collect(Collectors.toList());
        return new PageResult<>(total, voList, pageNum, pageSize);
    }

    @Override
    @Transactional
    public void submitForReview(Long userId, Long id) {
        Travelogue travelogue = travelogueMapper.findById(id);
        if (travelogue == null) {
            throw new BusinessException(404, "游记不存在");
        }
        if (!travelogue.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权操作他人游记");
        }
        if (!"DRAFT".equals(travelogue.getStatus()) && !"REJECTED".equals(travelogue.getStatus())) {
            throw new BusinessException(400, "只有草稿或已拒绝的游记才能提交审核");
        }
        travelogueMapper.updateStatus(id, "PENDING");
        memberService.awardTaskOnce(userId, 30, "travelogue:" + id, "发布游记 +30 积分");
    }

    @Override
    @Transactional
    public Travelogue updateTravelogue(Long userId, Long id, Travelogue travelogue) {
        Travelogue existing = travelogueMapper.findById(id);
        if (existing == null) {
            throw new BusinessException(404, "游记不存在");
        }
        if (!existing.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权修改他人游记");
        }
        travelogue.setId(id);
        travelogue.setContent(HtmlSanitizer.rich(travelogue.getContent()));
        travelogueMapper.update(travelogue);
        ragService.syncEntity("travelogue", id);
        return travelogueMapper.findById(id);
    }

    @Override
    @Transactional
    public void deleteTravelogue(Long userId, Long id) {
        Travelogue travelogue = travelogueMapper.findById(id);
        if (travelogue == null) {
            throw new BusinessException(404, "游记不存在");
        }
        if (!travelogue.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权删除他人游记");
        }
        travelogueMapper.deleteById(id);
    }

    @Override
    public SseEmitter injectMemory(Long id, Map<String, String> body) {
        SseEmitter emitter = new SseEmitter(120000L);
        CompletableFuture.runAsync(() -> {
            try {
                Travelogue travelogue = travelogueMapper.findById(id);
                if (travelogue == null) {
                    emitter.send(SseEmitter.event().data("{\"error\":\"游记不存在\"}"));
                    emitter.complete();
                    return;
                }
                String memory = body.get("memory");
                String content = body.get("content");
                if (memory == null || memory.isBlank()) {
                    emitter.send(SseEmitter.event().data("{\"error\":\"记忆点不能为空\"}"));
                    emitter.complete();
                    return;
                }

                String prompt = String.format("""
                        你是一位游记编辑助手。请将以下记忆点自然地融入游记内容中，保持原文风格和流畅性。
                        只输出修改后的完整游记内容，不要添加任何解释。

                        原始游记内容：
                        %s

                        要融入的记忆点：
                        %s

                        请输出修改后的完整游记内容：
                        """, content, memory);

                StringBuilder result = new StringBuilder();
                deepSeekService.streamReasoningWithCollect(prompt, emitter,
                        chunk -> {
                            try {
                                result.append(chunk);
                                emitter.send(SseEmitter.event().data(chunk));
                            } catch (Exception e) {
                                log.warn("SSE 发送异常", e);
                            }
                        },
                        fullContent -> {
                            try {
                                // AI 生成内容同样按白名单清洗后再回传/入库
                                String safeContent = HtmlSanitizer.rich(fullContent);
                                String json = String.format("{\"content\":%s}",
                                        objectMapper.writeValueAsString(safeContent));
                                emitter.send(SseEmitter.event().data(json));
                            } catch (Exception e) {
                                log.warn("SSE 发送结果异常", e);
                            }
                        });
            } catch (Exception e) {
                log.error("注入记忆点失败", e);
                try {
                    emitter.send(SseEmitter.event().data("{\"error\":\"注入失败\"}"));
                    emitter.complete();
                } catch (Exception ex) {
                    emitter.completeWithError(ex);
                }
            }
        });
        return emitter;
    }

    @Override
    public SseEmitter rewriteText(Long id, Map<String, String> body) {
        SseEmitter emitter = new SseEmitter(120000L);
        CompletableFuture.runAsync(() -> {
            try {
                String selectedText = body.get("selectedText");
                String instruction = body.get("instruction");
                if (selectedText == null || instruction == null) {
                    emitter.send(SseEmitter.event().data("{\"error\":\"参数不完整\"}"));
                    emitter.complete();
                    return;
                }

                String prompt = String.format("""
                        你是一位游记编辑助手。请根据用户的修改意图改写选中的文本。
                        只输出改写后的文本，不要添加任何解释或引号。

                        选中的文本：
                        "%s"

                        修改意图：
                        %s

                        改写后的文本：
                        """, selectedText, instruction);

                deepSeekService.streamChat(prompt, emitter);
            } catch (Exception e) {
                log.error("AI 改写失败", e);
                try {
                    emitter.send(SseEmitter.event().data("{\"error\":\"改写失败\"}"));
                    emitter.complete();
                } catch (Exception ex) {
                    emitter.completeWithError(ex);
                }
            }
        });
        return emitter;
    }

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
        // 解析JSON数组字段
        vo.setTravelStyle(parseJsonList(t.getTravelStyle()));
        vo.setTags(parseJsonList(t.getTags()));
        vo.setRelatedSpotIds(parseJsonLongList(t.getRelatedSpotIds()));
        vo.setRelatedFoodIds(parseJsonLongList(t.getRelatedFoodIds()));
        vo.setRelatedCultureIds(parseJsonLongList(t.getRelatedCultureIds()));
        // 设置默认计数
        if (vo.getLikesCount() == null) vo.setLikesCount(0);
        if (vo.getCommentsCount() == null) vo.setCommentsCount(0);
        if (vo.getFavoritesCount() == null) vo.setFavoritesCount(0);
        return vo;
    }

    private List<String> parseJsonList(String json) {
        if (json == null || json.isEmpty()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private List<Long> parseJsonLongList(String json) {
        if (json == null || json.isEmpty()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<Long>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
