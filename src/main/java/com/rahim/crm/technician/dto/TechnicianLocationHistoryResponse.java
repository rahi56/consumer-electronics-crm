package com.rahim.crm.technician.dto;

import java.time.LocalDateTime;

/** One GPS fix entry in a paginated location history response. */
public class TechnicianLocationHistoryResponse {

    private Long id;
    private Double latitude;
    private Double longitude;
    private Double accuracy;
    private LocalDateTime recordedAt;

    public TechnicianLocationHistoryResponse() {
    }

    public TechnicianLocationHistoryResponse(
            Long id,
            Double latitude,
            Double longitude,
            Double accuracy,
            LocalDateTime recordedAt
    ) {
        this.id = id;
        this.latitude = latitude;
        this.longitude = longitude;
        this.accuracy = accuracy;
        this.recordedAt = recordedAt;
    }

    public Long getId()                   { return id; }
    public Double getLatitude()           { return latitude; }
    public Double getLongitude()          { return longitude; }
    public Double getAccuracy()           { return accuracy; }
    public LocalDateTime getRecordedAt()  { return recordedAt; }
}
