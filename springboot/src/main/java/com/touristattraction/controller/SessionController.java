package com.touristattraction.controller;

import com.touristattraction.entity.ChatConversation;
import com.touristattraction.entity.ChatMessage;
import com.touristattraction.entity.vo.SessionDetailVO;
import com.touristattraction.entity.vo.SessionListVO;
import com.touristattraction.service.SessionService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 会话控制器
 */
@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;

    /**
     * 获取会话列表（分页）
     */
    @GetMapping
    public Result<PageResult<SessionListVO>> listSessions(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String type) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(sessionService.listSessions(userId, type, pageNum, pageSize));
    }

    /**
     * 获取会话详情
     */
    @GetMapping("/{id}")
    public Result<SessionDetailVO> getSessionDetail(@PathVariable Long id) {
        return Result.success(sessionService.getSessionDetail(SecurityUtil.getCurrentUserId(), id));
    }

    /**
     * 创建新会话
     */
    @PostMapping
    public Result<ChatConversation> createSession(@RequestBody Map<String, Object> body) {
        Long userId = SecurityUtil.getCurrentUserId();
        String type = (String) body.getOrDefault("type", "RECOMMEND");
        String title = (String) body.getOrDefault("title", "新对话");
        Long tripId = body.get("tripId") != null ? Long.valueOf(body.get("tripId").toString()) : null;
        return Result.success(sessionService.createSession(userId, type, title, tripId));
    }

    /**
     * 重命名会话
     */
    @PutMapping("/{id}")
    public Result<Void> renameSession(@PathVariable Long id, @RequestBody Map<String, String> body) {
        sessionService.renameSession(SecurityUtil.getCurrentUserId(), id, body.get("title"));
        return Result.success();
    }

    /**
     * 删除会话
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteSession(@PathVariable Long id) {
        sessionService.deleteSession(SecurityUtil.getCurrentUserId(), id);
        return Result.success();
    }

    /**
     * 获取会话消息列表
     */
    @GetMapping("/{id}/messages")
    public Result<List<ChatMessage>> getMessages(@PathVariable Long id) {
        return Result.success(sessionService.getMessages(SecurityUtil.getCurrentUserId(), id));
    }

    /**
     * 向会话追加消息
     */
    @PostMapping("/{id}/messages")
    public Result<ChatMessage> addMessage(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String role = body.get("role");
        String content = body.get("content");
        String metadata = body.get("metadata");
        return Result.success(sessionService.addMessage(SecurityUtil.getCurrentUserId(), id, role, content, metadata));
    }
}
