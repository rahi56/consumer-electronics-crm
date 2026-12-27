
package com.rahim.crm.technician.entity;

import com.rahim.crm.entity.User;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "technician_locations",
        indexes = {
                @Index(
                        name = "idx_location_technician_time",
                        columnList = "technician_id, recorded_at"
                ),
                @Index(
                        name = "idx_location_duty_session",
                        columnList = "duty_session_id"
                ),
                @Index(
                        name = "idx_location_session_recorded",
                        columnList = "duty_session_id, recorded_at"
                )
        }
)
public class TechnicianLocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "technician_id", nullable = false)
    private User technician;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "duty_session_id", nullable = false)
    private TechnicianDutySession dutySession;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    private Double accuracy;

    @Column(name = "recorded_at", nullable = false)
    private LocalDateTime recordedAt;

    public TechnicianLocation() {
    }

    @PrePersist
    protected void onCreate() {
        if (recordedAt == null) {
            recordedAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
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

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public Double getAccuracy() {
        return accuracy;
    }

    public void setAccuracy(Double accuracy) {
        this.accuracy = accuracy;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(LocalDateTime recordedAt) {
        this.recordedAt = recordedAt;
    }
}
