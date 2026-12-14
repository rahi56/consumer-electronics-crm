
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

    private static final Logger log =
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

    @Scheduled(fixedDelay = 30000)
    public void processExpiredAssignments() {

        List<TechnicianAssignment> expiredAssignments =
                assignmentRepository
                        .findAllByStatusAndResponseDeadlineLessThanEqualOrderByResponseDeadlineAsc(
                                AssignmentStatus.PENDING,
                                LocalDateTime.now()
                        );

        if (expiredAssignments.isEmpty()) {
            return;
        }

        log.info(
                "Found {} expired technician assignment offers",
                expiredAssignments.size()
        );

        for (TechnicianAssignment assignment : expiredAssignments) {

            try {
                assignmentService.expireAssignment(assignment.getId());

                log.info(
                        "Processed expired assignment: {}",
                        assignment.getId()
                );

            } catch (Exception exception) {
                log.error(
                        "Could not process expired assignment: {}",
                        assignment.getId(),
                        exception
                );
            }
        }
    }
}
