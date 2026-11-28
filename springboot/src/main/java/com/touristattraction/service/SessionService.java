package com.touristattraction.service;

import com.touristattraction.entity.ChatConversation;
import com.touristattraction.entity.ChatMessage;
import com.touristattraction.entity.vo.SessionDetailVO;
import com.touristattraction.entity.vo.SessionListVO;
import com.touristattraction.system.domain.PageResult;

import java.util.List;

/**
 * 会话服务接口
 */
public interface SessionService {

    /**
     * 获取会话列表（分页）
     */
    PageResult<SessionListVO> listSessions(Long userId, String type, int pageNum, int pageSize);

    /**
     * 获取会话详情（含消息列表或行程版本链）
     */
    SessionDetailVO getSessionDetail(Long userId, Long id);

    /**
     * 创建新会话
     */
    ChatConversation createSession(Long userId, String type, String title, Long tripId);

    /**
     * 重命名会话
     */
    void renameSession(Long userId, Long id, String title);

    /**
     * 删除会话
     */
    void deleteSession(Long userId, Long id);

    /**
     * 向会话追加消息
     */
    ChatMessage addMessage(Long userId, Long conversationId, String role, String content, String metadata);

    /**
     * 获取会话的消息列表
     */
    List<ChatMessage> getMessages(Long userId, Long conversationId);

    /**
     * 更新会话的标题（自动从首条用户消息提取）
     */
    void updateSessionTitle(Long conversationId);
}
