package vn.edu.hust.g8.wms.hci.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hust.g8.wms.foundation.ApiResponse;
import vn.edu.hust.g8.wms.pd.quantri.DashboardService;
import vn.edu.hust.g8.wms.pd.quantri.QuantriDtos;

import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private final DashboardService dashboardService;

    public HealthController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health() {
        return ApiResponse.ok(dashboardService.checkHealth());
    }

    @GetMapping("/dashboard/summary")
    public ApiResponse<QuantriDtos.DashboardSummaryResponse> dashboardSummary() {
        return ApiResponse.ok(dashboardService.getSummary());
    }
}
