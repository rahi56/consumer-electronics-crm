package com.rahim.crm.technician.dto;

import java.time.LocalDateTime;

public class TechnicianFeedbackResponse {

    private Long id;
    private Long complaintId;
    private String complaintNumber;
    private Long technicianId;
    private String technicianName;
    private Long customerId;
    private String customerName;
    private Integer rating;
    private String comment;
    private LocalDateTime createdAt;

    public TechnicianFeedbackResponse() {
    }

    public TechnicianFeedbackResponse(
            Long id,
            Long complaintId,
            String complaintNumber,
            Long technicianId,
            String technicianName,
            Long customerId,
            String customerName,
            Integer rating,
            String comment,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.complaintId = complaintId;
        this.complaintNumber = complaintNumber;
        this.technicianId = technicianId;
        this.technicianName = technicianName;
        this.customerId = customerId;
        this.customerName = customerName;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getComplaintId() { return complaintId; }
    public String getComplaintNumber() { return complaintNumber; }
    public Long getTechnicianId() { return technicianId; }
    public String getTechnicianName() { return technicianName; }
    public Long getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public Integer getRating() { return rating; }
    public String getComment() { return comment; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
