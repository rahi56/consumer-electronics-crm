package com.rahim.crm.complaint.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ResolveComplaintRequest {

    @NotBlank(message = "Resolution notes are required")
    @Size(
            min = 10,
            max = 2000,
            message = "Resolution notes must be between 10 and 2000 characters"
    )
    private String resolutionNotes;

    public ResolveComplaintRequest() {
    }

    public String getResolutionNotes() {
        return resolutionNotes;
    }

    public void setResolutionNotes(String resolutionNotes) {
        this.resolutionNotes = resolutionNotes;
    }
}
