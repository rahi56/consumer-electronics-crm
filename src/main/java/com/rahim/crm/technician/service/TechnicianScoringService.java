
package com.rahim.crm.technician.service;

import com.rahim.crm.entity.User;
import com.rahim.crm.technician.entity.TechnicianAssignment.AssignmentStatus;
import com.rahim.crm.technician.repository.TechnicianAssignmentRepository;
import com.rahim.crm.technician.repository.TechnicianAssignmentStats;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class TechnicianScoringService {

    private static final double DISTANCE_WEIGHT = 0.80;
    private static final double WORKLOAD_WEIGHT = 0.15;
    private static final double FAIRNESS_WEIGHT = 0.05;

    private final TechnicianAssignmentRepository assignmentRepository;

    public TechnicianScoringService(
            TechnicianAssignmentRepository assignmentRepository
    ) {
        this.assignmentRepository = assignmentRepository;
    }

    public Map<Long, TechnicianAssignmentStats> getAssignmentStatsForAllTechnicians() {

        LocalDateTime now = LocalDateTime.now();

        List<TechnicianAssignmentStats> stats =
                assignmentRepository.findTechnicianAssignmentStats(
                        AssignmentStatus.ACCEPTED,
                        now.minusHours(24),
                        now.minusDays(7)
                );

        Map<Long, TechnicianAssignmentStats> statsMap = new HashMap<>();

        for (TechnicianAssignmentStats stat : stats) {
            statsMap.put(stat.getTechnicianId(), stat);
        }

        return statsMap;
    }

    public double calculateScore(
            User technician,
            double distanceKm,
            double maxDistance,
            Map<Long, TechnicianAssignmentStats> statsMap
    ) {

        double distanceScore;

        if (maxDistance <= 0.0) {
            distanceScore = 1.0;
        } else {
            distanceScore = Math.max(
                    0.0,
                    1.0 - (distanceKm / maxDistance)
            );
        }

        TechnicianAssignmentStats stats =
                statsMap.get(technician.getId());

        long recentWorkload = stats == null
                ? 0L
                : stats.getRecentWorkload();

        long weeklyAssignments = stats == null
                ? 0L
                : stats.getWeeklyAssignments();

        double workloadScore =
                1.0 / (1.0 + recentWorkload);

        double fairnessScore =
                1.0 / (1.0 + weeklyAssignments);

        return (DISTANCE_WEIGHT * distanceScore)
                + (WORKLOAD_WEIGHT * workloadScore)
                + (FAIRNESS_WEIGHT * fairnessScore);
    }
}
