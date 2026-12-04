package com.rahim.crm.technician.controller;

import com.rahim.crm.Security.CustomUserPrincipal;
import com.rahim.crm.technician.dto.TechnicianFeedbackRequest;
import com.rahim.crm.technician.dto.TechnicianFeedbackResponse;
import com.rahim.crm.technician.service.TechnicianFeedbackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Technician Feedback", description = "Customer ratings and feedback for technicians")
public class TechnicianFeedbackController {

    private final TechnicianFeedbackService feedbackService;

    public TechnicianFeedbackController(TechnicianFeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping("/api/customer-portal/complaints/{complaintId}/feedback")
    @PreAuthorize("hasRole('CUSTOMER')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Submit rating and feedback for a completed repair")
    public TechnicianFeedbackResponse submitFeedback(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long complaintId,
            @Valid @RequestBody TechnicianFeedbackRequest request
    ) {
        return feedbackService.submitFeedback(principal.getId(), complaintId, request);
    }

    @GetMapping("/api/customer-portal/feedback")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "View feedback submitted by the authenticated customer")
    public List<TechnicianFeedbackResponse> getMyFeedback(
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return feedbackService.getMyFeedback(principal.getId());
    }

    @GetMapping("/api/technicians/{technicianId}/feedback")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_MANAGER')")
    @Operation(summary = "View all feedback for a technician")
    public List<TechnicianFeedbackResponse> getTechnicianFeedback(
            @PathVariable Long technicianId
    ) {
        return feedbackService.getTechnicianFeedback(technicianId);
    }
}
