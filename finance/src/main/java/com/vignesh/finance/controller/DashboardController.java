package com.vignesh.finance.controller;

import com.vignesh.finance.dto.response.DashboardSummaryResponse;
import com.vignesh.finance.service.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@CrossOrigin(origins = "*", maxAge = 3600)
public class DashboardController {

    @Autowired
    private DashboardService dashboardService;

    // ALL ROLES: Get summary (total income, expense, balance)
    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('VIEWER', 'ANALYST', 'ADMIN')")
    public ResponseEntity<DashboardSummaryResponse> getSummary() {
        return ResponseEntity.ok(dashboardService.getSummary());
    }

    // ALL ROLES: Get category-wise totals
    @GetMapping("/category-wise")
    @PreAuthorize("hasAnyRole('VIEWER', 'ANALYST', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> getCategoryWiseTotals() {
        return ResponseEntity.ok(Map.of("categoryTotals", dashboardService.getCategoryWiseTotals()));
    }

    // ALL ROLES: Get monthly trends
    @GetMapping("/trends")
    @PreAuthorize("hasAnyRole('VIEWER', 'ANALYST', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> getMonthlyTrends() {
        return ResponseEntity.ok(Map.of("trends", dashboardService.getMonthlyTrends()));
    }

    // ALL ROLES: Get recent activity
    @GetMapping("/recent")
    @PreAuthorize("hasAnyRole('VIEWER', 'ANALYST', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> getRecentActivity(
            @RequestParam(defaultValue = "5") int limit) {

        return ResponseEntity.ok(Map.of("recentActivity", dashboardService.getRecentActivity(limit)));
    }
}