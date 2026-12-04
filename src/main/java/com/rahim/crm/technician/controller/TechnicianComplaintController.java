package com.rahim.crm.technician.controller;

import com.rahim.crm.Security.CustomUserPrincipal;
import com.rahim.crm.complaint.dto.ComplaintActionRequest;
import com.rahim.crm.complaint.dto.ComplaintHistoryResponse;
import com.rahim.crm.complaint.dto.ComplaintResponse;
import com.rahim.crm.complaint.dto.RepairRecordRequest;
import com.rahim.crm.complaint.dto.RepairRecordResponse;
import com.rahim.crm.complaint.dto.ResolveComplaintRequest;
import com.rahim.crm.complaint.service.ComplaintService;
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
@RequestMapping("/api/technicians/complaints")
@PreAuthorize("hasRole('TECHNICIAN')")
@Tag(name = "Technician Complaints", description = "Technician repair workflow and progress updates")
public class TechnicianComplaintController {

    private final ComplaintService complaintService;

    public TechnicianComplaintController(ComplaintService complaintService) {
        this.complaintService = complaintService;
    }

    @GetMapping("/assigned")
    @Operation(summary = "List complaints assigned to the authenticated technician")
    public Page<ComplaintResponse> getAssignedComplaints(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        return complaintService.getTechnicianComplaints(principal.getId(), pageable);
    }

    @GetMapping("/{complaintId}/history")
    @Operation(summary = "View history of a complaint assigned to the technician")
    public List<ComplaintHistoryResponse> getComplaintHistory(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long complaintId
    ) {
        return complaintService.getTechnicianComplaintHistory(principal.getId(), complaintId);
    }

    @PostMapping("/{complaintId}/start")
    @Operation(summary = "Start repair work on an assigned complaint")
    public ComplaintResponse startWork(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long complaintId
    ) {
        return complaintService.startComplaintWork(principal.getId(), complaintId);
    }

    @PostMapping("/{complaintId}/notes")
    @Operation(summary = "Add diagnosis or repair progress notes")
    public ComplaintResponse addRepairNotes(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long complaintId,
            @Valid @RequestBody ComplaintActionRequest request
    ) {
        return complaintService.addRepairNotes(principal.getId(), complaintId, request);
    }

    @PostMapping("/{complaintId}/resolve")
    @Operation(summary = "Mark an assigned complaint as resolved with resolution notes")
    public ComplaintResponse resolveComplaint(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long complaintId,
            @Valid @RequestBody ResolveComplaintRequest request
    ) {
        return complaintService.resolveComplaint(principal.getId(), complaintId, request);
    }

    @PostMapping("/{complaintId}/repair-records")
    @Operation(summary = "Record diagnosis, parts used, and repair details")
    public RepairRecordResponse addRepairRecord(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long complaintId,
            @Valid @RequestBody RepairRecordRequest request
    ) {
        return complaintService.addRepairRecord(principal.getId(), complaintId, request);
    }

    @GetMapping("/{complaintId}/repair-records")
    @Operation(summary = "List repair records for an assigned complaint")
    public List<RepairRecordResponse> getRepairRecords(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long complaintId
    ) {
        return complaintService.getRepairRecords(principal.getId(), complaintId);
    }
}
