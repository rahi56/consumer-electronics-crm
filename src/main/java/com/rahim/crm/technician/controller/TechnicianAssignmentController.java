
package com.rahim.crm.technician.controller;

import com.rahim.crm.Security.CustomUserPrincipal;
import com.rahim.crm.technician.dto.TechnicianAssignmentResponse;
import com.rahim.crm.technician.entity.TechnicianAssignment;
import com.rahim.crm.technician.service.TechnicianAssignmentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/technicians/assignments")
@PreAuthorize("hasRole('TECHNICIAN')")
@Tag(name = "Technician Assignments", description = "Pending offers, assignment history, accept, and reject")
public class TechnicianAssignmentController {

    private final TechnicianAssignmentService assignmentService;

    public TechnicianAssignmentController(
            TechnicianAssignmentService assignmentService
    ) {
        this.assignmentService = assignmentService;
    }

    @GetMapping("/pending")
    public ResponseEntity<List<TechnicianAssignmentResponse>> getPendingAssignments(
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return ResponseEntity.ok(
                assignmentService.getPendingAssignments(principal.getId())
        );
    }

    @GetMapping("/history")
    public ResponseEntity<List<TechnicianAssignmentResponse>> getAssignmentHistory(
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return ResponseEntity.ok(
                assignmentService.getAssignmentHistory(principal.getId())
        );
    }

    @PostMapping("/{assignmentId}/accept")
    public ResponseEntity<Map<String, Object>> acceptAssignment(
            @PathVariable Long assignmentId,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        TechnicianAssignment assignment =
                assignmentService.acceptAssignment(
                        assignmentId,
                        principal.getId()
                );

        return ResponseEntity.ok(
                buildResponse(assignment, "Assignment response recorded")
        );
    }

    @PostMapping("/{assignmentId}/reject")
    public ResponseEntity<Map<String, Object>> rejectAssignment(
            @PathVariable Long assignmentId,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        TechnicianAssignment assignment =
                assignmentService.rejectAssignment(
                        assignmentId,
                        principal.getId()
                );

        return ResponseEntity.ok(
                buildResponse(assignment, "Assignment rejected")
        );
    }

    private Map<String, Object> buildResponse(
            TechnicianAssignment assignment,
            String message
    ) {
        Map<String, Object> response = new LinkedHashMap<>();

        response.put("success", true);
        response.put("message", message);
        response.put("assignmentId", assignment.getId());
        response.put("status", assignment.getStatus());
        response.put("complaintId", assignment.getComplaint().getId());
        response.put("technicianId", assignment.getTechnician().getId());
        response.put("assignedAt", assignment.getAssignedAt());
        response.put("responseDeadline", assignment.getResponseDeadline());
        response.put("respondedAt", assignment.getRespondedAt());

        return response;
    }
}
