package com.touristattraction.mapper;

import com.touristattraction.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 聊天消息 Mapper
 */
@Mapper
public interface ChatMessageMapper {

    List<ChatMessage> findByConversationId(@Param("conversationId") Long conversationId);

    int insert(ChatMessage message);

    int deleteByConversationId(@Param("conversationId") Long conversationId);
}
