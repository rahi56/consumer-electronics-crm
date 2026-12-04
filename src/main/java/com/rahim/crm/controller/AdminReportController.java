package com.rahim.crm.controller;

import com.rahim.crm.dto.AdminDashboardSummaryResponse;
import com.rahim.crm.service.AdminReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/reports")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Reports", description = "System-wide statistics and dashboard summary")
public class AdminReportController {

    private final AdminReportService adminReportService;

    public AdminReportController(AdminReportService adminReportService) {
        this.adminReportService = adminReportService;
    }

    @GetMapping("/summary")
    @Operation(summary = "Get system-wide CRM dashboard summary")
    public AdminDashboardSummaryResponse getSummary() {
        return adminReportService.getDashboardSummary();
    }
}
