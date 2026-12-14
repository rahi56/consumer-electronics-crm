
package com.rahim.crm.technician.service;

import com.rahim.crm.auth.UserRepository;
import com.rahim.crm.complaint.entity.Complaint;
import com.rahim.crm.complaint.entity.ComplaintActionType;
import com.rahim.crm.complaint.entity.ComplaintHistory;
import com.rahim.crm.complaint.entity.ComplaintStatus;
import com.rahim.crm.complaint.repository.ComplaintHistoryRepository;
import com.rahim.crm.complaint.repository.ComplaintRepository;
import com.rahim.crm.entity.Role;
import com.rahim.crm.entity.User;
import com.rahim.crm.technician.dto.TechnicianAssignmentResponse;
import com.rahim.crm.technician.entity.TechnicianAssignment;
import com.rahim.crm.technician.entity.TechnicianAssignment.AssignmentStatus;
import com.rahim.crm.technician.entity.TechnicianDutySession;
import com.rahim.crm.technician.entity.TechnicianLocation;
import com.rahim.crm.technician.repository.TechnicianAssignmentRepository;
import com.rahim.crm.technician.repository.TechnicianDutySessionRepository;
import com.rahim.crm.technician.repository.TechnicianLocationRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class TechnicianAssignmentService {

    private final TechnicianAssignmentRepository assignmentRepository;
    private final TechnicianDutySessionRepository dutySessionRepository;
    private final TechnicianLocationRepository locationRepository;
    private final ComplaintRepository complaintRepository;
    private final ComplaintHistoryRepository historyRepository;
    private final UserRepository userRepository;
    private final TechnicianEligibilityService eligibilityService;

    public TechnicianAssignmentService(
            TechnicianAssignmentRepository assignmentRepository,
            TechnicianDutySessionRepository dutySessionRepository,
            TechnicianLocationRepository locationRepository,
            ComplaintRepository complaintRepository,
            ComplaintHistoryRepository historyRepository,
            UserRepository userRepository,
            TechnicianEligibilityService eligibilityService
    ) {
        this.assignmentRepository = assignmentRepository;
        this.dutySessionRepository = dutySessionRepository;
        this.locationRepository = locationRepository;
        this.complaintRepository = complaintRepository;
        this.historyRepository = historyRepository;
        this.userRepository = userRepository;
        this.eligibilityService = eligibilityService;
    }

    // ---------------------------------------------------------
    // DUTY SESSION REVALIDATION
    // ---------------------------------------------------------

    private Optional<TechnicianDutySession> getActiveDutySession(
            Long technicianId
    ) {
        return dutySessionRepository.findFirstByTechnician_IdAndStatus(
                technicianId,
                TechnicianDutySession.DutyStatus.ACTIVE
        );
    }

    // ---------------------------------------------------------
    // GPS LOCATION REVALIDATION
    // ---------------------------------------------------------

    private Optional<TechnicianLocation> getFreshLocation(
            Long technicianId,
            Long dutySessionId
    ) {
        return locationRepository
                .findFirstByTechnician_IdAndDutySession_IdOrderByRecordedAtDesc(
                        technicianId,
                        dutySessionId
                )
                .filter(location -> {
                    long age = Duration.between(
                            location.getRecordedAt(),
                            LocalDateTime.now()
                    ).toSeconds();

                    return age >= 0
                            && age <= TechnicianLocationService.STALE_THRESHOLD_SECONDS;
                });
    }

    // ---------------------------------------------------------
    // COMPLAINT HISTORY
    // ---------------------------------------------------------

    private void recordHistory(
            Complaint complaint,
            User performedBy,
            ComplaintActionType actionType,
            String reason
    ) {
        ComplaintHistory history = new ComplaintHistory();

        history.setComplaint(complaint);
        history.setPerformedBy(performedBy);
        history.setActionType(actionType);
        history.setReason(reason);

        historyRepository.save(history);
    }

    // ---------------------------------------------------------
    // CREATE ASSIGNMENT OFFER
    // ---------------------------------------------------------

    public Optional<TechnicianAssignment> createAssignmentOffer(
            Long complaintId
    ) {
        Complaint complaint = complaintRepository
                .findByIdForUpdate(complaintId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Complaint not found")
                );

        if (complaint.getAssignedTechnician() != null) {
            throw new IllegalStateException(
                    "Complaint already has an assigned technician"
            );
        }

        if (complaint.getStatus() == ComplaintStatus.RESOLVED
                || complaint.getStatus() == ComplaintStatus.CLOSED) {
            throw new IllegalStateException(
                    "Cannot assign a technician to a resolved or closed complaint"
            );
        }

        if (complaint.getAssignedManager() == null) {
            throw new IllegalStateException(
                    "Complaint has no assigned branch manager"
            );
        }

        if (assignmentRepository.existsByComplaint_IdAndStatus(
                complaintId,
                AssignmentStatus.PENDING
        )) {
            throw new IllegalStateException(
                    "Complaint already has a pending assignment"
            );
        }

        // Eligibility filtering and weighted ranking are handled
        // by TechnicianEligibilityService.
        List<TechnicianCandidate> candidates =
                eligibilityService.findEligibleTechnicians(complaint);

        for (TechnicianCandidate candidate : candidates) {

            Long technicianId = candidate.getTechnician().getId();

            // Lock technician before rechecking availability.
            User technician = userRepository
                    .findByIdForUpdate(technicianId)
                    .orElseThrow(() ->
                            new IllegalStateException("Technician not found")
                    );

            if (!technician.isEnabled()) {
                continue;
            }

            if (technician.getRole() != Role.TECHNICIAN
                    || technician.getBranch() == null
                    || !technician.getBranch().getId().equals(
                    complaint.getBranch().getId()
            )) {
                continue;
            }

            if (complaintRepository
                    .existsByAssignedTechnician_IdAndStatusNotIn(
                            technicianId,
                            List.of(
                                    ComplaintStatus.RESOLVED,
                                    ComplaintStatus.CLOSED
                            )
                    )) {
                continue;
            }

            if (assignmentRepository.existsByTechnician_IdAndStatus(
                    technicianId,
                    AssignmentStatus.PENDING
            )) {
                continue;
            }

            Optional<TechnicianDutySession> activeSession =
                    getActiveDutySession(technicianId);

            if (activeSession.isEmpty()
                    || !activeSession.get().getId().equals(
                    candidate.getDutySession().getId()
            )) {
                continue;
            }

            // Recheck the latest GPS location before creating the offer.
            Optional<TechnicianLocation> freshLocation =
                    getFreshLocation(
                            technicianId,
                            activeSession.get().getId()
                    );

            if (freshLocation.isEmpty()) {
                continue;
            }

            LocalDateTime now = LocalDateTime.now();

            TechnicianAssignment assignment =
                    new TechnicianAssignment();

            assignment.setComplaint(complaint);
            assignment.setTechnician(technician);
            assignment.setDutySession(activeSession.get());
            assignment.setStatus(AssignmentStatus.PENDING);
            assignment.setAssignedAt(now);
            assignment.setResponseDeadline(now.plusMinutes(5));

            TechnicianAssignment savedAssignment =
                    assignmentRepository.save(assignment);

            recordHistory(
                    complaint,
                    complaint.getAssignedManager(),
                    ComplaintActionType.TECHNICIAN_ASSIGNMENT_OFFERED,
                    "Assignment offer sent to technician "
                            + technician.getName()
                            + ". Response deadline: "
                            + savedAssignment.getResponseDeadline()
            );

            return Optional.of(savedAssignment);
        }

        // No eligible technician. Complaint remains unassigned.
        return Optional.empty();
    }

    // ---------------------------------------------------------
    // ACCEPT ASSIGNMENT
    // ---------------------------------------------------------

    public TechnicianAssignment acceptAssignment(
            Long assignmentId,
            Long technicianId
    ) {
        TechnicianAssignment assignment = assignmentRepository
                .findByIdForUpdate(assignmentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Assignment not found")
                );

        if (!assignment.getTechnician().getId().equals(technicianId)) {
            throw new IllegalStateException(
                    "This assignment does not belong to you"
            );
        }

        if (assignment.getStatus() != AssignmentStatus.PENDING) {
            throw new IllegalStateException(
                    "This assignment is no longer pending"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        if (assignment.getResponseDeadline() == null
                || !now.isBefore(assignment.getResponseDeadline())) {

            expireLockedAssignment(
                    assignment,
                    now,
                    "Assignment offer expired because the response deadline passed."
            );

            return assignment;
        }

        Complaint complaint = complaintRepository
                .findByIdForUpdate(assignment.getComplaint().getId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Complaint not found")
                );

        if (complaint.getAssignedTechnician() != null) {
            throw new IllegalStateException(
                    "Complaint already has an assigned technician"
            );
        }

        if (complaint.getStatus() == ComplaintStatus.RESOLVED
                || complaint.getStatus() == ComplaintStatus.CLOSED) {
            throw new IllegalStateException(
                    "Cannot assign a technician to a resolved or closed complaint"
            );
        }

        User technician = userRepository
                .findByIdForUpdate(technicianId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Technician not found")
                );

        if (!technician.isEnabled()
                || technician.getRole() != Role.TECHNICIAN
                || technician.getBranch() == null
                || complaint.getBranch() == null
                || !technician.getBranch().getId().equals(
                complaint.getBranch().getId()
        )) {

            throw new IllegalStateException(
                    "Technician account or branch is not eligible"
            );
        }

        TechnicianDutySession activeSession = dutySessionRepository
                .findActiveSessionForUpdate(technicianId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "You are not currently on duty"
                        )
                );

        if (!activeSession.getId().equals(
                assignment.getDutySession().getId()
        )) {
            throw new IllegalStateException(
                    "Your active duty session does not match this offer"
            );
        }

        if (complaintRepository.existsByAssignedTechnician_IdAndStatusNotIn(
                technicianId,
                List.of(
                        ComplaintStatus.RESOLVED,
                        ComplaintStatus.CLOSED
                )
        )) {
            throw new IllegalStateException(
                    "You already have an active complaint"
            );
        }

        assignment.setStatus(AssignmentStatus.ACCEPTED);
        assignment.setRespondedAt(now);

        complaint.setAssignedTechnician(technician);

        assignmentRepository.save(assignment);
        complaintRepository.save(complaint);

        recordHistory(
                complaint,
                technician,
                ComplaintActionType.TECHNICIAN_ASSIGNMENT_ACCEPTED,
                "Technician " + technician.getName()
                        + " accepted the assignment."
        );

        return assignment;
    }

    // ---------------------------------------------------------
    // REJECT ASSIGNMENT
    // ---------------------------------------------------------

    public TechnicianAssignment rejectAssignment(
            Long assignmentId,
            Long technicianId
    ) {
        TechnicianAssignment assignment = assignmentRepository
                .findByIdForUpdate(assignmentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Assignment not found")
                );

        if (!assignment.getTechnician().getId().equals(technicianId)) {
            throw new IllegalStateException(
                    "This assignment does not belong to you"
            );
        }

        if (assignment.getStatus() != AssignmentStatus.PENDING) {
            throw new IllegalStateException(
                    "This assignment is no longer pending"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        if (assignment.getResponseDeadline() == null
                || !now.isBefore(assignment.getResponseDeadline())) {

            expireLockedAssignment(
                    assignment,
                    now,
                    "Assignment offer expired before the technician responded."
            );

            return assignment;
        }

        assignment.setStatus(AssignmentStatus.REJECTED);
        assignment.setRespondedAt(now);

        assignmentRepository.saveAndFlush(assignment);

        Complaint complaint = assignment.getComplaint();

        recordHistory(
                complaint,
                assignment.getTechnician(),
                ComplaintActionType.TECHNICIAN_ASSIGNMENT_REJECTED,
                "Technician " + assignment.getTechnician().getName()
                        + " rejected the assignment."
        );

        // Offer the complaint to the next eligible technician.
        createAssignmentOffer(complaint.getId());

        return assignment;
    }

    // ---------------------------------------------------------
    // EXPIRE ASSIGNMENT
    // ---------------------------------------------------------

    public void expireAssignment(Long assignmentId) {

        TechnicianAssignment assignment =
                assignmentRepository.findByIdForUpdate(assignmentId)
                        .orElse(null);

        if (assignment == null) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        if (assignment.getStatus() != AssignmentStatus.PENDING
                || assignment.getResponseDeadline() == null
                || assignment.getResponseDeadline().isAfter(now)) {
            return;
        }

        expireLockedAssignment(
                assignment,
                now,
                "Assignment offer expired because the technician did not respond within 5 minutes."
        );
    }

    private void expireLockedAssignment(
            TechnicianAssignment assignment,
            LocalDateTime now,
            String reason
    ) {
        assignment.setStatus(AssignmentStatus.EXPIRED);
        assignment.setRespondedAt(now);

        assignmentRepository.saveAndFlush(assignment);

        Complaint complaint = assignment.getComplaint();

        recordHistory(
                complaint,
                assignment.getTechnician(),
                ComplaintActionType.TECHNICIAN_ASSIGNMENT_EXPIRED,
                reason
        );

        // Try the next eligible technician.
        createAssignmentOffer(complaint.getId());
    }

    // ---------------------------------------------------------
    // GET PENDING ASSIGNMENTS
    // ---------------------------------------------------------

    @Transactional(readOnly = true)
    public List<TechnicianAssignmentResponse> getPendingAssignments(
            Long technicianId
    ) {
        return assignmentRepository
                .findAllByTechnician_IdAndStatusOrderByAssignedAtDesc(
                        technicianId,
                        AssignmentStatus.PENDING
                )
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // ---------------------------------------------------------
    // GET ASSIGNMENT HISTORY
    // ---------------------------------------------------------

    @Transactional(readOnly = true)
    public List<TechnicianAssignmentResponse> getAssignmentHistory(
            Long technicianId
    ) {
        return assignmentRepository
                .findAllByTechnician_IdOrderByAssignedAtDesc(technicianId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // ---------------------------------------------------------
    // MAP RESPONSE
    // ---------------------------------------------------------

    public TechnicianAssignmentResponse mapToResponse(
            TechnicianAssignment assignment
    ) {
        Complaint complaint = assignment.getComplaint();
        User technician = assignment.getTechnician();

        return new TechnicianAssignmentResponse(
                assignment.getId(),
                assignment.getStatus(),
                complaint.getId(),
                complaint.getComplaintNumber(),
                complaint.getSubject(),
                complaint.getDescription(),
                complaint.getServiceLatitude(),
                complaint.getServiceLongitude(),
                complaint.getBranch() != null
                        ? complaint.getBranch().getId() : null,
                complaint.getBranch() != null
                        ? complaint.getBranch().getName() : null,
                technician.getId(),
                technician.getName(),
                assignment.getAssignedAt(),
                assignment.getResponseDeadline(),
                assignment.getRespondedAt()
        );
    }
}
