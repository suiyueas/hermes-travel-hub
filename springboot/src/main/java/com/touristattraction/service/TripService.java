package com.touristattraction.service;

import com.touristattraction.entity.Trip;
import com.touristattraction.entity.dto.TripGenerateDTO;
import com.touristattraction.system.domain.PageResult;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * 行程服务接口
 */
public interface TripService {

    Trip generateTrip(Long userId, TripGenerateDTO dto);

    Trip getTripById(Long id);

    List<Trip> getTripsByUserId(Long userId);

    Trip updateTrip(Long userId, Long tripId, Trip trip);

    void deleteTrip(Long userId, Long tripId);

    SseEmitter adjustTrip(Long userId, Long tripId, String instruction);

    List<Trip> getTripVersions(Long userId, Long tripId);

    /** 发布行程（仅所有者） */
    Trip publishTrip(Long userId, Long tripId);

    /** 分享广场：公开行程分页列表 */
    PageResult<Trip> getPublishedTrips(int pageNum, int pageSize);

    /** 分享页：匿名可读的已发布行程 */
    Trip getPublishedTripById(Long id);

    /** 复制行程：生成属于当前用户的新记录 */
    Trip copyTrip(Long userId, Long tripId);
}
