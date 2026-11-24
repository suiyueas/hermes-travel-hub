package com.touristattraction.controller;

import com.touristattraction.entity.Trip;
import com.touristattraction.entity.dto.TripAdjustDTO;
import com.touristattraction.entity.dto.TripGenerateDTO;
import com.touristattraction.service.TripService;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.SecurityUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * 行程控制器
 */
@RestController
@RequestMapping("/api/trips")
@RequiredArgsConstructor
public class TripController {

    private final TripService tripService;

    @PostMapping("/generate")
    public Result<Trip> generateTrip(@Valid @RequestBody TripGenerateDTO dto) {
        return Result.success(tripService.generateTrip(SecurityUtil.getCurrentUserId(), dto));
    }

    @GetMapping("/{id}")
    public Result<Trip> getTrip(@PathVariable Long id) {
        return Result.success(tripService.getTripById(id));
    }

    @GetMapping
    public Result<List<Trip>> getMyTrips() {
        return Result.success(tripService.getTripsByUserId(SecurityUtil.getCurrentUserId()));
    }

    @PutMapping("/{id}")
    public Result<Trip> updateTrip(@PathVariable Long id, @RequestBody Trip trip) {
        return Result.success(tripService.updateTrip(SecurityUtil.getCurrentUserId(), id, trip));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteTrip(@PathVariable Long id) {
        tripService.deleteTrip(SecurityUtil.getCurrentUserId(), id);
        return Result.success();
    }

    /**
     * 自然语言微调行程（SSE 流式）
     */
    @PostMapping("/{id}/adjust")
    public SseEmitter adjustTrip(@PathVariable Long id, @Valid @RequestBody TripAdjustDTO dto) {
        return tripService.adjustTrip(SecurityUtil.getCurrentUserId(), id, dto.getInstruction());
    }

    /**
     * 获取行程版本链
     */
    @GetMapping("/{id}/versions")
    public Result<List<Trip>> getTripVersions(@PathVariable Long id) {
        return Result.success(tripService.getTripVersions(id));
    }
}
