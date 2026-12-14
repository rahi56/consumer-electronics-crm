
package com.rahim.crm.technician.service;

import com.rahim.crm.entity.User;
import com.rahim.crm.technician.entity.TechnicianDutySession;
import com.rahim.crm.technician.entity.TechnicianLocation;

public class TechnicianCandidate {

    private final User technician;
    private final TechnicianDutySession dutySession;
    private final TechnicianLocation location;
    private final double distanceKm;

    private double schedulingScore;

    public TechnicianCandidate(
            User technician,
            TechnicianDutySession dutySession,
            TechnicianLocation location,
            double distanceKm
    ) {
        this.technician = technician;
        this.dutySession = dutySession;
        this.location = location;
        this.distanceKm = distanceKm;
    }

    public User getTechnician() {
        return technician;
    }

    public TechnicianDutySession getDutySession() {
        return dutySession;
    }

    public TechnicianLocation getLocation() {
        return location;
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    public double getSchedulingScore() {
        return schedulingScore;
    }

    public void setSchedulingScore(double schedulingScore) {
        this.schedulingScore = schedulingScore;
    }
}

