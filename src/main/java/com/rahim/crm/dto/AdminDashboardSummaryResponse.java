package com.rahim.crm.dto;

public class AdminDashboardSummaryResponse {

    private long totalBranches;
    private long activeBranches;
    private long totalCustomers;
    private long activeDutyTechnicians;
    private long totalComplaints;
    private long openComplaints;
    private long inProgressComplaints;
    private long resolvedComplaints;
    private long closedComplaints;
    private long unassignedComplaints;
    private Double averageTechnicianRating;

    public AdminDashboardSummaryResponse() {
    }

    public AdminDashboardSummaryResponse(
            long totalBranches,
            long activeBranches,
            long totalCustomers,
            long activeDutyTechnicians,
            long totalComplaints,
            long openComplaints,
            long inProgressComplaints,
            long resolvedComplaints,
            long closedComplaints,
            long unassignedComplaints,
            Double averageTechnicianRating
    ) {
        this.totalBranches = totalBranches;
        this.activeBranches = activeBranches;
        this.totalCustomers = totalCustomers;
        this.activeDutyTechnicians = activeDutyTechnicians;
        this.totalComplaints = totalComplaints;
        this.openComplaints = openComplaints;
        this.inProgressComplaints = inProgressComplaints;
        this.resolvedComplaints = resolvedComplaints;
        this.closedComplaints = closedComplaints;
        this.unassignedComplaints = unassignedComplaints;
        this.averageTechnicianRating = averageTechnicianRating;
    }

    public long getTotalBranches() { return totalBranches; }
    public long getActiveBranches() { return activeBranches; }
    public long getTotalCustomers() { return totalCustomers; }
    public long getActiveDutyTechnicians() { return activeDutyTechnicians; }
    public long getTotalComplaints() { return totalComplaints; }
    public long getOpenComplaints() { return openComplaints; }
    public long getInProgressComplaints() { return inProgressComplaints; }
    public long getResolvedComplaints() { return resolvedComplaints; }
    public long getClosedComplaints() { return closedComplaints; }
    public long getUnassignedComplaints() { return unassignedComplaints; }
    public Double getAverageTechnicianRating() { return averageTechnicianRating; }
}
