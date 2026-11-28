package com.touristattraction.mapper;

import com.touristattraction.entity.Trip;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 行程 Mapper
 */
@Mapper
public interface TripMapper {

    Trip findById(@Param("id") Long id);

    List<Trip> findByUserId(@Param("userId") Long userId);

    List<Trip> findPublished(@Param("pageSize") Integer pageSize, @Param("offset") Integer offset);

    long countPublished();

    Trip findPublishedById(@Param("id") Long id);

    int insert(Trip trip);

    int update(Trip trip);

    int deleteById(@Param("id") Long id);

    long countAll();

    List<Trip> findByParentId(@Param("parentTripId") Long parentTripId);

    List<Trip> findByConversationId(@Param("conversationId") Long conversationId);

    Trip findLatestByParentId(@Param("parentTripId") Long parentTripId);
}
