package com.campusmind.controller;

import com.campusmind.common.ApiResponse;
import com.campusmind.common.RequireRole;
import com.campusmind.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@RequireRole({"admin", "cadre"})
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public ApiResponse<Map<String, Object>> summary() {
        return ApiResponse.ok(dashboardService.summary());
    }

    @GetMapping("/crowding-trend")
    public ApiResponse<List<Map<String, Object>>> crowdingTrend() {
        return ApiResponse.ok(dashboardService.crowdingTrend());
    }

    @GetMapping("/activity-stats")
    public ApiResponse<List<Map<String, Object>>> activityStats() {
        return ApiResponse.ok(dashboardService.activityStats());
    }

    @GetMapping("/repair-stats")
    public ApiResponse<Map<String, Object>> repairStats() {
        return ApiResponse.ok(dashboardService.repairStats());
    }

    @GetMapping("/seat-usage")
    public ApiResponse<List<Map<String, Object>>> seatUsage() {
        return ApiResponse.ok(dashboardService.seatUsage());
    }

    @GetMapping("/dish-top")
    public ApiResponse<List<Map<String, Object>>> dishTop() {
        return ApiResponse.ok(dashboardService.dishTop());
    }

    @GetMapping("/recent")
    public ApiResponse<List<Map<String, Object>>> recent() {
        return ApiResponse.ok(dashboardService.recent());
    }
}
