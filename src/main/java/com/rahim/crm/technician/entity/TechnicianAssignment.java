
package com.rahim.crm.technician.entity;

import com.rahim.crm.complaint.entity.Complaint;
import com.rahim.crm.entity.User;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "technician_assignments",
        indexes = {
                @Index(name = "idx_assignment_complaint",
                        columnList = "complaint_id"),
                @Index(name = "idx_assignment_technician",
                        columnList = "technician_id"),
                @Index(name = "idx_assignment_status",
                        columnList = "status"),
                @Index(name = "idx_assignment_deadline",
                        columnList = "response_deadline"),
                @Index(name = "idx_assignment_tech_status",
                        columnList = "technician_id, status")
        }
)
public class TechnicianAssignment {

    public enum AssignmentStatus {
        PENDING,
        ACCEPTED,
        REJECTED,
        EXPIRED,
        CANCELLED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "complaint_id", nullable = false)
    private Complaint complaint;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "technician_id", nullable = false)
    private User technician;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "duty_session_id", nullable = false)
    private TechnicianDutySession dutySession;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssignmentStatus status = AssignmentStatus.PENDING;

    @Column(nullable = false)
    private LocalDateTime assignedAt;

    @Column(name = "response_deadline", nullable = false)
    private LocalDateTime responseDeadline;

    private LocalDateTime respondedAt;

    public TechnicianAssignment() {
    }

    @PrePersist
    protected void onCreate() {
        if (assignedAt == null) {
            assignedAt = LocalDateTime.now();
        }

        if (status == null) {
            status = AssignmentStatus.PENDING;
        }
    }

    public Long getId() {
        return id;
    }

    public Complaint getComplaint() {
        return complaint;
    }

    public void setComplaint(Complaint complaint) {
        this.complaint = complaint;
    }

    public User getTechnician() {
        return technician;
    }

    public void setTechnician(User technician) {
        this.technician = technician;
    }

    public TechnicianDutySession getDutySession() {
        return dutySession;
    }

    public void setDutySession(TechnicianDutySession dutySession) {
        this.dutySession = dutySession;
    }

    public AssignmentStatus getStatus() {
        return status;
    }

    public void setStatus(AssignmentStatus status) {
        this.status = status;
    }

    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }

    public void setAssignedAt(LocalDateTime assignedAt) {
        this.assignedAt = assignedAt;
    }

    public LocalDateTime getResponseDeadline() {
        return responseDeadline;
    }

    public void setResponseDeadline(LocalDateTime responseDeadline) {
        this.responseDeadline = responseDeadline;
    }

    public LocalDateTime getRespondedAt() {
        return respondedAt;
    }

    public void setRespondedAt(LocalDateTime respondedAt) {
        this.respondedAt = respondedAt;
    }
}
