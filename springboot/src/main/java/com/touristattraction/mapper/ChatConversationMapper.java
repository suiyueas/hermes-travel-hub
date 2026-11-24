package com.touristattraction.mapper;

import com.touristattraction.entity.ChatConversation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 会话 Mapper
 */
@Mapper
public interface ChatConversationMapper {

    ChatConversation findById(@Param("id") Long id);

    List<ChatConversation> findByUserId(@Param("userId") Long userId,
                                        @Param("type") String type,
                                        @Param("offset") int offset,
                                        @Param("limit") int limit);

    /**
     * 根据用户ID和类型查询会话列表（不分页）
     */
    List<ChatConversation> findByUserIdAndType(@Param("userId") Long userId,
                                                @Param("type") String type);

    long countByUserId(@Param("userId") Long userId, @Param("type") String type);

    int insert(ChatConversation conversation);

    int update(ChatConversation conversation);

    int deleteById(@Param("id") Long id);
}
