package com.touristattraction.service;

import com.touristattraction.entity.Trip;
import com.touristattraction.entity.dto.TripGenerateDTO;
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

    List<Trip> getTripVersions(Long tripId);
}
