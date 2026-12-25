package com.rahim.crm.technician.dto;

import java.time.LocalDateTime;

public class TechnicianLocationResponse {

    private Long technicianId;
    private String technicianName;
    private String technicianCode;

    private Long branchId;
    private String branchName;

    private Long dutySessionId;
    private String dutyStatus;

    private Double latitude;
    private Double longitude;
    private Double accuracy;

    private LocalDateTime recordedAt;

    /**
     * How many seconds ago this GPS fix was recorded.
     * Calculated by the service at response time using server clock.
     */
    private long locationAgeSeconds;

    /**
     * True when locationAgeSeconds exceeds the freshness threshold (120 s).
     * The automatic assignment engine must reject stale locations.
     */
    private boolean stale;

    public TechnicianLocationResponse() {
    }

    public TechnicianLocationResponse(
            Long technicianId,
            String technicianName,
            String technicianCode,
            Long branchId,
            String branchName,
            Long dutySessionId,
            String dutyStatus,
            Double latitude,
            Double longitude,
            Double accuracy,
            LocalDateTime recordedAt,
            long locationAgeSeconds,
            boolean stale
    ) {
        this.technicianId = technicianId;
        this.technicianName = technicianName;
        this.technicianCode = technicianCode;
        this.branchId = branchId;
        this.branchName = branchName;
        this.dutySessionId = dutySessionId;
        this.dutyStatus = dutyStatus;
        this.latitude = latitude;
        this.longitude = longitude;
        this.accuracy = accuracy;
        this.recordedAt = recordedAt;
        this.locationAgeSeconds = locationAgeSeconds;
        this.stale = stale;
    }

    public Long getTechnicianId()         { return technicianId; }
    public String getTechnicianName()     { return technicianName; }
    public String getTechnicianCode()     { return technicianCode; }
    public Long getBranchId()             { return branchId; }
    public String getBranchName()         { return branchName; }
    public Long getDutySessionId()        { return dutySessionId; }
    public String getDutyStatus()         { return dutyStatus; }
    public Double getLatitude()           { return latitude; }
    public Double getLongitude()          { return longitude; }
    public Double getAccuracy()           { return accuracy; }
    public LocalDateTime getRecordedAt()  { return recordedAt; }
    public long getLocationAgeSeconds()   { return locationAgeSeconds; }
    public boolean isStale()              { return stale; }
}
