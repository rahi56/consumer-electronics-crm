package com.rahim.crm.complaint.dto;

import com.rahim.crm.repair.entity.RepairStatus;

import java.time.LocalDateTime;

public class RepairRecordResponse {

    private Long id;
    private String repairNumber;

    private Long complaintId;
    private String complaintNumber;

    private Long technicianId;
    private String technicianName;

    private Long branchId;
    private String branchName;

    private String diagnosis;
    private String repairNotes;

    private RepairStatus status;

    private boolean warrantyCovered;

    private LocalDateTime serviceDate;
    private LocalDateTime completedAt;

    public RepairRecordResponse() {
    }

    public RepairRecordResponse(
            Long id,
            String repairNumber,
            Long complaintId,
            String complaintNumber,
            Long technicianId,
            String technicianName,
            Long branchId,
            String branchName,
            String diagnosis,
            String repairNotes,
            RepairStatus status,
            boolean warrantyCovered,
            LocalDateTime serviceDate,
            LocalDateTime completedAt
    ) {
        this.id = id;
        this.repairNumber = repairNumber;
        this.complaintId = complaintId;
        this.complaintNumber = complaintNumber;
        this.technicianId = technicianId;
        this.technicianName = technicianName;
        this.branchId = branchId;
        this.branchName = branchName;
        this.diagnosis = diagnosis;
        this.repairNotes = repairNotes;
        this.status = status;
        this.warrantyCovered = warrantyCovered;
        this.serviceDate = serviceDate;
        this.completedAt = completedAt;
    }

    public Long getId() {
        return id;
    }

    public String getRepairNumber() {
        return repairNumber;
    }

    public Long getComplaintId() {
        return complaintId;
    }

    public String getComplaintNumber() {
        return complaintNumber;
    }

    public Long getTechnicianId() {
        return technicianId;
    }

    public String getTechnicianName() {
        return technicianName;
    }

    public Long getBranchId() {
        return branchId;
    }

    public String getBranchName() {
        return branchName;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public String getRepairNotes() {
        return repairNotes;
    }

    public RepairStatus getStatus() {
        return status;
    }

    public boolean isWarrantyCovered() {
        return warrantyCovered;
    }

    public LocalDateTime getServiceDate() {
        return serviceDate;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }
}