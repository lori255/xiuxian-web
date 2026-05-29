package com.xiuxian.game.facility.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.facility.dto.FacilityActionRequest;
import com.xiuxian.game.facility.dto.FacilityActionResponse;
import com.xiuxian.game.facility.dto.FacilityOverviewResponse;
import com.xiuxian.game.facility.service.FacilityService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/facilities")
public class FacilityController {

    private final FacilityService facilityService;

    public FacilityController(FacilityService facilityService) {
        this.facilityService = facilityService;
    }

    @GetMapping
    public ApiResponse<FacilityOverviewResponse> overview(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(facilityService.overview(playerId));
    }

    @PostMapping("/unlock")
    public ApiResponse<FacilityActionResponse> unlock(@CurrentPlayerId Long playerId, @RequestBody(required = false) FacilityActionRequest request) {
        String facilityCode = request == null ? null : request.facilityCode();
        return ApiResponse.ok(facilityService.unlock(playerId, facilityCode));
    }

    @PostMapping("/upgrade")
    public ApiResponse<FacilityActionResponse> upgrade(@CurrentPlayerId Long playerId, @RequestBody(required = false) FacilityActionRequest request) {
        String facilityCode = request == null ? null : request.facilityCode();
        return ApiResponse.ok(facilityService.upgrade(playerId, facilityCode));
    }
}
