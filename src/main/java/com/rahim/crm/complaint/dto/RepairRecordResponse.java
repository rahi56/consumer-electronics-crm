package com.rahim.crm.complaint.dto;

import java.time.LocalDateTime;

public class RepairRecordResponse {

    private Long id;
    private Long complaintId;
    private String complaintNumber;
    private Long technicianId;
    private String technicianName;
    private String diagnosis;
    private String partsUsed;
    private String repairNotes;
    private boolean warrantyCovered;
    private LocalDateTime serviceDate;

    public RepairRecordResponse() {
    }

    public RepairRecordResponse(
            Long id,
            Long complaintId,
            String complaintNumber,
            Long technicianId,
            String technicianName,
            String diagnosis,
            String partsUsed,
            String repairNotes,
            boolean warrantyCovered,
            LocalDateTime serviceDate
    ) {
        this.id = id;
        this.complaintId = complaintId;
        this.complaintNumber = complaintNumber;
        this.technicianId = technicianId;
        this.technicianName = technicianName;
        this.diagnosis = diagnosis;
        this.partsUsed = partsUsed;
        this.repairNotes = repairNotes;
        this.warrantyCovered = warrantyCovered;
        this.serviceDate = serviceDate;
    }

    public Long getId() { return id; }
    public Long getComplaintId() { return complaintId; }
    public String getComplaintNumber() { return complaintNumber; }
    public Long getTechnicianId() { return technicianId; }
    public String getTechnicianName() { return technicianName; }
    public String getDiagnosis() { return diagnosis; }
    public String getPartsUsed() { return partsUsed; }
    public String getRepairNotes() { return repairNotes; }
    public boolean isWarrantyCovered() { return warrantyCovered; }
    public LocalDateTime getServiceDate() { return serviceDate; }
}
