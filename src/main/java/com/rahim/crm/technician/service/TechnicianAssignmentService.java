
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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional
public class TechnicianAssignmentService {

    private final TechnicianAssignmentRepository assignmentRepository;
    private final TechnicianDutySessionRepository dutySessionRepository;
    private final TechnicianLocationRepository locationRepository;
    private final ComplaintRepository complaintRepository;
    private final ComplaintHistoryRepository historyRepository;
    private final UserRepository userRepository;

    public TechnicianAssignmentService(
            TechnicianAssignmentRepository assignmentRepository,
            TechnicianDutySessionRepository dutySessionRepository,
            TechnicianLocationRepository locationRepository,
            ComplaintRepository complaintRepository,
            ComplaintHistoryRepository historyRepository,
            UserRepository userRepository
    ) {
        this.assignmentRepository = assignmentRepository;
        this.dutySessionRepository = dutySessionRepository;
        this.locationRepository = locationRepository;
        this.complaintRepository = complaintRepository;
        this.historyRepository = historyRepository;
        this.userRepository = userRepository;
    }

    private Optional<TechnicianDutySession> getActiveDutySession(
            Long technicianId
    ) {
        return dutySessionRepository.findFirstByTechnician_IdAndStatus(
                technicianId,
                TechnicianDutySession.DutyStatus.ACTIVE
        );
    }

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

    private double calculateDistance(
            double lat1,
            double lon1,
            double lat2,
            double lon2
    ) {
        final double EARTH_RADIUS_KM = 6371.0;

        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);

        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2)
                * Math.sin(lonDistance / 2);

        double c = 2 * Math.atan2(
                Math.sqrt(a),
                Math.sqrt(1 - a)
        );

        return EARTH_RADIUS_KM * c;
    }

    private List<TechnicianCandidate> findEligibleTechnicians(
            Complaint complaint
    ) {
        if (complaint.getBranch() == null
                || complaint.getServiceLatitude() == null
                || complaint.getServiceLongitude() == null) {
            throw new IllegalStateException(
                    "Complaint branch or service location is missing"
            );
        }

        Long branchId = complaint.getBranch().getId();

        Set<Long> previouslyAttempted = new HashSet<>();

        assignmentRepository
                .findAllByComplaint_IdOrderByAssignedAtAsc(complaint.getId())
                .forEach(assignment ->
                        previouslyAttempted.add(
                                assignment.getTechnician().getId()
                        )
                );

        List<ComplaintStatus> inactiveStatuses = List.of(
                ComplaintStatus.RESOLVED,
                ComplaintStatus.CLOSED
        );

        List<TechnicianCandidate> candidates = new ArrayList<>();

        List<User> technicians = userRepository.findAllByBranch_IdAndRole(
                branchId,
                Role.TECHNICIAN
        );

        for (User technician : technicians) {

            if (!technician.isEnabled()) {
                continue;
            }

            if (previouslyAttempted.contains(technician.getId())) {
                continue;
            }

            if (complaintRepository
                    .existsByAssignedTechnician_IdAndStatusNotIn(
                            technician.getId(),
                            inactiveStatuses
                    )) {
                continue;
            }

            if (assignmentRepository.existsByTechnician_IdAndStatus(
                    technician.getId(),
                    AssignmentStatus.PENDING
            )) {
                continue;
            }

            Optional<TechnicianDutySession> activeSession =
                    getActiveDutySession(technician.getId());

            if (activeSession.isEmpty()) {
                continue;
            }

            Optional<TechnicianLocation> freshLocation =
                    getFreshLocation(
                            technician.getId(),
                            activeSession.get().getId()
                    );

            if (freshLocation.isEmpty()) {
                continue;
            }

            double distanceKm = calculateDistance(
                    complaint.getServiceLatitude(),
                    complaint.getServiceLongitude(),
                    freshLocation.get().getLatitude(),
                    freshLocation.get().getLongitude()
            );

            candidates.add(
                    new TechnicianCandidate(
                            technician,
                            activeSession.get(),
                            freshLocation.get(),
                            distanceKm
                    )
            );
        }

        candidates.sort(
                Comparator.comparingDouble(
                        TechnicianCandidate::getDistanceKm
                )
        );

        return candidates;
    }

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

    public Optional<TechnicianAssignment> createAssignmentOffer(
            Long complaintId
    ) {
        // Lock complaint during assignment processing.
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

        List<TechnicianCandidate> candidates =
                findEligibleTechnicians(complaint);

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

        return Optional.empty();
    }

    public TechnicianAssignment acceptAssignment(
            Long assignmentId,
            Long technicianId
    ) {
        // Lock the assignment.
        TechnicianAssignment assignment = assignmentRepository
                .findByIdForUpdate(assignmentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Assignment not found")
                );

        // Verify ownership.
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

        // Expire an offer if its deadline has passed.
        if (assignment.getResponseDeadline() == null
                || !now.isBefore(assignment.getResponseDeadline())) {

            expireLockedAssignment(
                    assignment,
                    now,
                    "Assignment offer expired because the response deadline passed."
            );

            return assignment;
        }

        // Lock complaint before assigning the technician.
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

        // Lock and validate technician.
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

        // Verify that the technician is still on the offered duty session.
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

        // Ensure the technician has no other active complaint.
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

        // Accept the assignment.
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

    public TechnicianAssignment rejectAssignment(
            Long assignmentId,
            Long technicianId
    ) {
        // Lock the assignment.
        TechnicianAssignment assignment = assignmentRepository
                .findByIdForUpdate(assignmentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Assignment not found")
                );

        // Verify ownership.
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

        // An overdue offer must expire, not be rejected.
        if (assignment.getResponseDeadline() == null
                || !now.isBefore(assignment.getResponseDeadline())) {

            expireLockedAssignment(
                    assignment,
                    now,
                    "Assignment offer expired before the technician responded."
            );

            return assignment;
        }

        // Reject the offer.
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

        // Try the next eligible technician.
        createAssignmentOffer(complaint.getId());

        return assignment;
    }

    /**
     * Called by the scheduler to expire an overdue assignment.
     */
    public void expireAssignment(Long assignmentId) {

        TechnicianAssignment assignment =
                assignmentRepository.findByIdForUpdate(assignmentId)
                        .orElse(null);

        if (assignment == null) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        // Ignore assignments that are already handled or not overdue.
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

    /**
     * Expires a locked assignment, records history, and tries the next
     * eligible technician.
     */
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

    @Transactional(readOnly = true)
    public List<TechnicianAssignmentResponse> getPendingAssignments(Long technicianId) {
        return assignmentRepository
                .findAllByTechnician_IdAndStatusOrderByAssignedAtDesc(
                        technicianId,
                        AssignmentStatus.PENDING
                )
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TechnicianAssignmentResponse> getAssignmentHistory(Long technicianId) {
        return assignmentRepository
                .findAllByTechnician_IdOrderByAssignedAtDesc(technicianId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public TechnicianAssignmentResponse mapToResponse(TechnicianAssignment assignment) {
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
                complaint.getBranch() != null ? complaint.getBranch().getId() : null,
                complaint.getBranch() != null ? complaint.getBranch().getName() : null,
                technician.getId(),
                technician.getName(),
                assignment.getAssignedAt(),
                assignment.getResponseDeadline(),
                assignment.getRespondedAt()
        );
    }

    private static class TechnicianCandidate {

        private final User technician;
        private final TechnicianDutySession dutySession;
        private final TechnicianLocation location;
        private final double distanceKm;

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
    }
}
