package com.rahim.crm.manager.controller;

import com.rahim.crm.Security.CustomUserPrincipal;
import com.rahim.crm.complaint.dto.ComplaintActionRequest;
import com.rahim.crm.complaint.dto.ComplaintHistoryResponse;
import com.rahim.crm.complaint.dto.ComplaintResponse;
import com.rahim.crm.complaint.dto.TechnicianAssignmentRequest;
import com.rahim.crm.manager.service.ManagerComplaintService;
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

    private final ManagerComplaintService managerComplaintService;

    public ManagerComplaintController(ManagerComplaintService managerComplaintService) {
        this.managerComplaintService = managerComplaintService;
    }

    @GetMapping
    @Operation(summary = "List branch manager complaints (paginated)")
    public Page<ComplaintResponse> getMyComplaints(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        return managerComplaintService.getManagerComplaints(principal.getId(), pageable);
    }

    @GetMapping("/unassigned")
    @Operation(summary = "List unassigned complaints for manual intervention")
    public Page<ComplaintResponse> getUnassignedComplaints(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        return managerComplaintService.getUnassignedManagerComplaints(principal.getId(), pageable);
    }

    @GetMapping("/{complaintId}/offers")
    @Operation(summary = "List assignment offers for a complaint")
    public List<TechnicianAssignmentResponse> getComplaintOffers(
            @PathVariable Long complaintId,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return managerComplaintService.getComplaintOffers(principal.getId(), complaintId);
    }

    @GetMapping("/{complaintId}/history")
    @Operation(summary = "View complaint history")
    public List<ComplaintHistoryResponse> getComplaintHistory(
            @PathVariable Long complaintId,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return managerComplaintService.getManagerComplaintHistory(principal.getId(), complaintId);
    }

    @PostMapping("/{complaintId}/auto-assign")
    @Operation(summary = "Automatically offer complaint to the nearest eligible technician")
    public TechnicianAssignmentResponse autoAssignNearestTechnician(
            @PathVariable Long complaintId,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return managerComplaintService.autoAssignNearestTechnician(
                principal.getId(),
                complaintId
        );
    }

    @PostMapping("/{complaintId}/assign-technician")
    @Operation(summary = "Manually assign a technician to an unassigned complaint")
    public ComplaintResponse assignTechnician(
            @PathVariable Long complaintId,
            @Valid @RequestBody TechnicianAssignmentRequest request,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return managerComplaintService.assignTechnician(
                principal.getId(),
                complaintId,
                request.getTechnicianId()
        );
    }

    @PostMapping("/{complaintId}/reassign")
    @Operation(summary = "Reassign a complaint to another eligible technician")
    public ComplaintResponse reassignTechnician(
            @PathVariable Long complaintId,
            @Valid @RequestBody TechnicianAssignmentRequest request,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return managerComplaintService.reassignTechnician(
                principal.getId(),
                complaintId,
                request.getTechnicianId()
        );
    }

    @PostMapping("/{complaintId}/review")
    @Operation(summary = "Mark an OPEN or REOPENED complaint as UNDER_REVIEW")
    public ComplaintResponse reviewComplaint(
            @PathVariable Long complaintId,
            @Valid @RequestBody ComplaintActionRequest request,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return managerComplaintService.reviewComplaint(principal.getId(), complaintId, request);
    }

    @PostMapping("/{complaintId}/appeal/accept")
    @Operation(summary = "Accept a customer appeal and reopen the complaint")
    public ComplaintResponse acceptAppeal(
            @PathVariable Long complaintId,
            @Valid @RequestBody ComplaintActionRequest request,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return managerComplaintService.acceptAppeal(principal.getId(), complaintId, request);
    }

    @PostMapping("/{complaintId}/appeal/reject")
    @Operation(summary = "Reject a customer appeal and close the complaint")
    public ComplaintResponse rejectAppeal(
            @PathVariable Long complaintId,
            @Valid @RequestBody ComplaintActionRequest request,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return managerComplaintService.rejectAppeal(principal.getId(), complaintId, request);
    }

    @PostMapping("/{complaintId}/close")
    @Operation(summary = "Close a resolved complaint")
    public ComplaintResponse closeComplaint(
            @PathVariable Long complaintId,
            @Valid @RequestBody ComplaintActionRequest request,
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return managerComplaintService.closeComplaintByManager(principal.getId(), complaintId, request);
    }
}
