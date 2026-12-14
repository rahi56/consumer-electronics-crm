package com.rahim.crm.technician.service;

import com.rahim.crm.entity.User;
import com.rahim.crm.technician.repository.TechnicianAssignmentRepository;
import com.rahim.crm.technician.repository.TechnicianAssignmentStats;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class TechnicianScoringServiceTest {

    @Mock
    private TechnicianAssignmentRepository assignmentRepository;

    @InjectMocks
    private TechnicianScoringService scoringService;

    @Test
    void calculateScore_appliesWeighted80Distance15Workload5Fairness() {
        User nearLight = new User();
        ReflectionTestUtils.setField(nearLight, "id", 1L);

        User farBusy = new User();
        ReflectionTestUtils.setField(farBusy, "id", 2L);

        TechnicianAssignmentStats busyStats = new TechnicianAssignmentStats() {
            @Override public Long getTechnicianId() { return 2L; }
            @Override public Long getRecentWorkload() { return 4L; }
            @Override public Long getWeeklyAssignments() { return 10L; }
        };

        Map<Long, TechnicianAssignmentStats> statsMap = Map.of(2L, busyStats);

        double nearScore = scoringService.calculateScore(nearLight, 1.0, 10.0, statsMap);
        double farScore = scoringService.calculateScore(farBusy, 9.0, 10.0, statsMap);

        // nearLight: 0.80*(0.9) + 0.15*(1.0) + 0.05*(1.0) = 0.72 + 0.15 + 0.05 = 0.92
        assertEquals(0.92, nearScore, 1e-6);
        assertTrue(nearScore > farScore);
    }
}
