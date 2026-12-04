
package com.rahim.crm.technician.scheduler;

import com.rahim.crm.technician.entity.TechnicianAssignment;
import com.rahim.crm.technician.entity.TechnicianAssignment.AssignmentStatus;
import com.rahim.crm.technician.repository.TechnicianAssignmentRepository;
import com.rahim.crm.technician.service.TechnicianAssignmentService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class TechnicianAssignmentScheduler {

    private static final Logger logger =
            LoggerFactory.getLogger(TechnicianAssignmentScheduler.class);

    private final TechnicianAssignmentRepository assignmentRepository;
    private final TechnicianAssignmentService assignmentService;

    public TechnicianAssignmentScheduler(
            TechnicianAssignmentRepository assignmentRepository,
            TechnicianAssignmentService assignmentService
    ) {
        this.assignmentRepository = assignmentRepository;
        this.assignmentService = assignmentService;
    }

    @Scheduled(fixedDelay = 30_000)
    public void expireOverdueAssignments() {

        LocalDateTime now = LocalDateTime.now();

        List<TechnicianAssignment> overdueAssignments =
                assignmentRepository
                        .findAllByStatusAndResponseDeadlineLessThanEqualOrderByResponseDeadlineAsc(
                                AssignmentStatus.PENDING,
                                now
                        );

        for (TechnicianAssignment assignment : overdueAssignments) {

            try {
                assignmentService.expireAssignment(
                        assignment.getId()
                );

                logger.info(
                        "Processed assignment expiration: {}",
                        assignment.getId()
                );

            } catch (Exception exception) {

                logger.error(
                        "Failed to expire assignment: {}",
                        assignment.getId(),
                        exception
                );
            }
        }
    }
}
