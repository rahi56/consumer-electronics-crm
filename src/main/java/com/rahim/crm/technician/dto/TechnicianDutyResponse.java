
package com.rahim.crm.technician.dto;

import com.rahim.crm.technician.entity.TechnicianDutySession;
import java.time.LocalDateTime;

public class TechnicianDutyResponse {

    private Long sessionId;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private TechnicianDutySession.DutyStatus status;

    public TechnicianDutyResponse() {
    }

    public TechnicianDutyResponse(
            Long sessionId,
            LocalDateTime startedAt,
            LocalDateTime endedAt,
            TechnicianDutySession.DutyStatus status
    ) {
        this.sessionId = sessionId;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.status = status;
    }

    public Long getSessionId() {
        return sessionId;
    }

    public void setSessionId(Long sessionId) {
        this.sessionId = sessionId;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public LocalDateTime getEndedAt() {
        return endedAt;
    }

    public void setEndedAt(LocalDateTime endedAt) {
        this.endedAt = endedAt;
    }

    public TechnicianDutySession.DutyStatus getStatus() {
        return status;
    }

    public void setStatus(TechnicianDutySession.DutyStatus status) {
        this.status = status;
    }
}
