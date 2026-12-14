
package com.rahim.crm.complaint.controller;

import com.rahim.crm.complaint.dto.ComplaintActionRequest;
import com.rahim.crm.complaint.dto.ComplaintHistoryResponse;
import com.rahim.crm.complaint.dto.ComplaintResponse;
import com.rahim.crm.complaint.dto.TechnicianAssignmentRequest;
import com.rahim.crm.complaint.service.ComplaintService;
import com.rahim.crm.Security.CustomUserPrincipal;
import com.rahim.crm.technician.dto.TechnicianAssignmentResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/manager/complaints")
@PreAuthorize("hasRole('BRANCH_MANAGER')")
@Tag(name = "Manager Complaints", description = "Branch manager complaint management and technician assignment")
public class ManagerComplaintController {

    private final ComplaintService complaintService;

    public ManagerComplaintController(ComplaintService complaintService) {
        this.complaintService = complaintService;
    }

    // View complaints assigned to the authenticated manager (paginated)
    @GetMapping
    @Operation(summary = "List branch manager complaints (paginated)")
    public Page<ComplaintResponse> getMyComplaints(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        return complaintService.getManagerComplaints(principal.getId(), pageable);
    }

    // View unassigned complaints for the authenticated manager (paginated)
    @GetMapping("/unassigned")
    @Operation(summary = "List unassigned complaints for manual intervention")
    public Page<ComplaintResponse> getUnassignedComplaints(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        return complaintService.getUnassignedManagerComplaints(principal.getId(), pageable);
    }

    // View assignment offers for a complaint
    @GetMapping("/{complaintId}/offers")
    @Operation(summary = "List assignment offers for a complaint")
    public List<TechnicianAssignmentResponse> getComplaintOffers(
            @PathVariable Long complaintId,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return complaintService.getComplaintOffers(principal.getId(), complaintId);
    }

    // View history of a complaint
    @GetMapping("/{complaintId}/history")
    @Operation(summary = "View complaint history")
    public List<ComplaintHistoryResponse> getComplaintHistory(
            @PathVariable Long complaintId,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return complaintService.getManagerComplaintHistory(principal.getId(), complaintId);
    }

    // Trigger automatic nearest-technician assignment
    @PostMapping("/{complaintId}/auto-assign")
    @Operation(summary = "Automatically offer complaint to the nearest eligible technician")
    public TechnicianAssignmentResponse autoAssignNearestTechnician(
            @PathVariable Long complaintId,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return complaintService.autoAssignNearestTechnician(
                principal.getId(),
                complaintId
        );
    }

    // Assign a technician to a complaint
    @PostMapping("/{complaintId}/assign-technician")
    @Operation(summary = "Manually assign a technician to an unassigned complaint")
    public ComplaintResponse assignTechnician(
            @PathVariable Long complaintId,
            @Valid @RequestBody TechnicianAssignmentRequest request,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return complaintService.assignTechnician(
                principal.getId(),
                complaintId,
                request.getTechnicianId()
        );
    }

    // Reassign a technician to a complaint
    @PostMapping("/{complaintId}/reassign")
    @Operation(summary = "Reassign a complaint to another eligible technician")
    public ComplaintResponse reassignTechnician(
            @PathVariable Long complaintId,
            @Valid @RequestBody TechnicianAssignmentRequest request,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return complaintService.reassignTechnician(
                principal.getId(),
                complaintId,
                request.getTechnicianId()
        );
    }

    // Move complaint to UNDER_REVIEW
    @PostMapping("/{complaintId}/review")
    @Operation(summary = "Mark an OPEN or REOPENED complaint as UNDER_REVIEW")
    public ComplaintResponse reviewComplaint(
            @PathVariable Long complaintId,
            @Valid @RequestBody ComplaintActionRequest request,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return complaintService.reviewComplaint(principal.getId(), complaintId, request);
    }

    // Accept an appeal
    @PostMapping("/{complaintId}/appeal/accept")
    @Operation(summary = "Accept a customer appeal and reopen the complaint")
    public ComplaintResponse acceptAppeal(
            @PathVariable Long complaintId,
            @Valid @RequestBody ComplaintActionRequest request,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return complaintService.acceptAppeal(principal.getId(), complaintId, request);
    }

    // Reject an appeal
    @PostMapping("/{complaintId}/appeal/reject")
    @Operation(summary = "Reject a customer appeal and close the complaint")
    public ComplaintResponse rejectAppeal(
            @PathVariable Long complaintId,
            @Valid @RequestBody ComplaintActionRequest request,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return complaintService.rejectAppeal(principal.getId(), complaintId, request);
    }

    // Close a resolved complaint
    @PostMapping("/{complaintId}/close")
    @Operation(summary = "Close a resolved complaint")
    public ComplaintResponse closeComplaint(
            @PathVariable Long complaintId,
            @Valid @RequestBody ComplaintActionRequest request,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return complaintService.closeComplaintByManager(principal.getId(), complaintId, request);
    }

}
