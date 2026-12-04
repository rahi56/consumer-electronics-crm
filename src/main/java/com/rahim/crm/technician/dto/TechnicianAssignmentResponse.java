package com.rahim.crm.technician.dto;

import com.rahim.crm.technician.entity.TechnicianAssignment.AssignmentStatus;

import java.time.LocalDateTime;

public class TechnicianAssignmentResponse {

    private Long assignmentId;
    private AssignmentStatus status;
    private Long complaintId;
    private String complaintNumber;
    private String complaintSubject;
    private String complaintDescription;
    private Double serviceLatitude;
    private Double serviceLongitude;
    private Long branchId;
    private String branchName;
    private Long technicianId;
    private String technicianName;
    private LocalDateTime assignedAt;
    private LocalDateTime responseDeadline;
    private LocalDateTime respondedAt;

    public TechnicianAssignmentResponse() {
    }

    public TechnicianAssignmentResponse(
            Long assignmentId,
            AssignmentStatus status,
            Long complaintId,
            String complaintNumber,
            String complaintSubject,
            String complaintDescription,
            Double serviceLatitude,
            Double serviceLongitude,
            Long branchId,
            String branchName,
            Long technicianId,
            String technicianName,
            LocalDateTime assignedAt,
            LocalDateTime responseDeadline,
            LocalDateTime respondedAt
    ) {
        this.assignmentId = assignmentId;
        this.status = status;
        this.complaintId = complaintId;
        this.complaintNumber = complaintNumber;
        this.complaintSubject = complaintSubject;
        this.complaintDescription = complaintDescription;
        this.serviceLatitude = serviceLatitude;
        this.serviceLongitude = serviceLongitude;
        this.branchId = branchId;
        this.branchName = branchName;
        this.technicianId = technicianId;
        this.technicianName = technicianName;
        this.assignedAt = assignedAt;
        this.responseDeadline = responseDeadline;
        this.respondedAt = respondedAt;
    }

    public Long getAssignmentId() { return assignmentId; }
    public AssignmentStatus getStatus() { return status; }
    public Long getComplaintId() { return complaintId; }
    public String getComplaintNumber() { return complaintNumber; }
    public String getComplaintSubject() { return complaintSubject; }
    public String getComplaintDescription() { return complaintDescription; }
    public Double getServiceLatitude() { return serviceLatitude; }
    public Double getServiceLongitude() { return serviceLongitude; }
    public Long getBranchId() { return branchId; }
    public String getBranchName() { return branchName; }
    public Long getTechnicianId() { return technicianId; }
    public String getTechnicianName() { return technicianName; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
    public LocalDateTime getResponseDeadline() { return responseDeadline; }
    public LocalDateTime getRespondedAt() { return respondedAt; }
}
