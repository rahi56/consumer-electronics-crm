package com.rahim.crm.complaint.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RepairRecordRequest {

    @NotBlank(message = "Diagnosis is required")
    @Size(max = 1000, message = "Diagnosis must not exceed 1000 characters")
    private String diagnosis;

    @Size(max = 1000, message = "Parts used must not exceed 1000 characters")
    private String partsUsed;

    @NotBlank(message = "Repair notes are required")
    @Size(max = 2000, message = "Repair notes must not exceed 2000 characters")
    private String repairNotes;

    private boolean warrantyCovered = false;

    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
    public String getPartsUsed() { return partsUsed; }
    public void setPartsUsed(String partsUsed) { this.partsUsed = partsUsed; }
    public String getRepairNotes() { return repairNotes; }
    public void setRepairNotes(String repairNotes) { this.repairNotes = repairNotes; }
    public boolean isWarrantyCovered() { return warrantyCovered; }
    public void setWarrantyCovered(boolean warrantyCovered) { this.warrantyCovered = warrantyCovered; }
}
