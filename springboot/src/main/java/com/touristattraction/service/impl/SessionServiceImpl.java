package com.touristattraction.service.impl;

import com.touristattraction.entity.ChatConversation;
import com.touristattraction.entity.ChatMessage;
import com.touristattraction.entity.Trip;
import com.touristattraction.entity.vo.SessionDetailVO;
import com.touristattraction.entity.vo.SessionListVO;
import com.touristattraction.mapper.ChatConversationMapper;
import com.touristattraction.mapper.ChatMessageMapper;
import com.touristattraction.mapper.TripMapper;
import com.touristattraction.service.SessionService;
import com.touristattraction.system.domain.PageResult;
import com.touristattraction.system.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 会话服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SessionServiceImpl implements SessionService {

    private final ChatConversationMapper conversationMapper;
    private final ChatMessageMapper messageMapper;
    private final TripMapper tripMapper;

    @Override
    public PageResult<SessionListVO> listSessions(Long userId, String type, int pageNum, int pageSize) {
        int offset = (pageNum - 1) * pageSize;
        List<ChatConversation> conversations = conversationMapper.findByUserId(userId, type, offset, pageSize);
        long total = conversationMapper.countByUserId(userId, type);

        List<SessionListVO> rows = conversations.stream().map(conv -> {
            SessionListVO vo = new SessionListVO();
            vo.setId(conv.getId());
            vo.setType(conv.getType());
            vo.setTitle(conv.getTitle() != null ? conv.getTitle() : "未命名会话");
            vo.setTripId(conv.getTripId());
            vo.setCreatedAt(conv.getCreatedAt());
            vo.setUpdatedAt(conv.getUpdatedAt());

            // 获取消息数量和最后一条消息
            List<ChatMessage> messages = messageMapper.findByConversationId(conv.getId());
            vo.setMessageCount((long) messages.size());
            if (!messages.isEmpty()) {
                ChatMessage lastMsg = messages.get(messages.size() - 1);
                String summary = lastMsg.getContent();
                if (summary != null && summary.length() > 50) {
                    summary = summary.substring(0, 50) + "...";
                }
                vo.setLastMessage(summary);
            }
            return vo;
        }).collect(Collectors.toList());

        return new PageResult<>(total, rows, pageNum, pageSize);
    }

    @Override
    public SessionDetailVO getSessionDetail(Long userId, Long id) {
        ChatConversation conv = getOwnedConversation(userId, id);

        SessionDetailVO vo = new SessionDetailVO();
        vo.setId(conv.getId());
        vo.setType(conv.getType());
        vo.setTitle(conv.getTitle());
        vo.setTripId(conv.getTripId());
        vo.setCreatedAt(conv.getCreatedAt());
        vo.setUpdatedAt(conv.getUpdatedAt());

        // 加载消息列表
        List<ChatMessage> messages = messageMapper.findByConversationId(conv.getId());
        vo.setMessages(messages);

        // 如果是行程类型，加载行程和版本链
        if ("TRIP".equals(conv.getType()) && conv.getTripId() != null) {
            Trip currentTrip = tripMapper.findById(conv.getTripId());
            vo.setCurrentTrip(currentTrip);

            // 获取版本链
            List<Trip> versions = new ArrayList<>();
            Trip parent = currentTrip;
            while (parent != null && parent.getParentTripId() != null) {
                Trip prev = tripMapper.findById(parent.getParentTripId());
                if (prev != null) {
                    versions.add(prev);
                    parent = prev;
                } else {
                    break;
                }
            }
            vo.setTripVersions(versions);
        }

        return vo;
    }

    @Override
    @Transactional
    public ChatConversation createSession(Long userId, String type, String title, Long tripId) {
        ChatConversation conv = new ChatConversation();
        conv.setUserId(userId);
        conv.setType(type);
        conv.setTitle(title);
        conv.setTripId(tripId);
        conversationMapper.insert(conv);
        return conv;
    }

    @Override
    @Transactional
    public void renameSession(Long userId, Long id, String title) {
        ChatConversation conv = getOwnedConversation(userId, id);
        conv.setTitle(title);
        conversationMapper.update(conv);
    }

    @Override
    @Transactional
    public void deleteSession(Long userId, Long id) {
        getOwnedConversation(userId, id);
        // 级联删除消息（通过外键 ON DELETE CASCADE）
        conversationMapper.deleteById(id);
    }

    @Override
    @Transactional
    public ChatMessage addMessage(Long userId, Long conversationId, String role, String content, String metadata) {
        getOwnedConversation(userId, conversationId);
        ChatMessage msg = new ChatMessage();
        msg.setConversationId(conversationId);
        msg.setRole(role);
        msg.setContent(content);
        msg.setMetadata(metadata);
        messageMapper.insert(msg);
        return msg;
    }

    @Override
    public List<ChatMessage> getMessages(Long userId, Long conversationId) {
        getOwnedConversation(userId, conversationId);
        return messageMapper.findByConversationId(conversationId);
    }

    /**
     * 校验会话归属，防止越权读取/修改/删除他人会话。
     * 与 AiGuideServiceImpl 的 checkSessionOwner 保持一致。
     */
    private ChatConversation getOwnedConversation(Long userId, Long sessionId) {
        ChatConversation conv = conversationMapper.findById(sessionId);
        if (conv == null) {
            throw new BusinessException(404, "会话不存在");
        }
        if (userId == null || !java.util.Objects.equals(conv.getUserId(), userId)) {
            throw new BusinessException(403, "无权访问该会话");
        }
        return conv;
    }

    @Override
    @Transactional
    public void updateSessionTitle(Long conversationId) {
        ChatConversation conv = conversationMapper.findById(conversationId);
        if (conv == null) {
            return;
        }
        // 如果标题已有且不是默认的，保留
        if (conv.getTitle() != null && !conv.getTitle().isEmpty() && !conv.getTitle().equals("新对话")) {
            return;
        }
        // 从首条用户消息提取标题
        List<ChatMessage> messages = messageMapper.findByConversationId(conversationId);
        for (ChatMessage msg : messages) {
            if ("user".equals(msg.getRole())) {
                String content = msg.getContent();
                String title = content.length() > 30 ? content.substring(0, 30) + "..." : content;
                conv.setTitle(title);
                conversationMapper.update(conv);
                return;
            }
        }
    }
}
