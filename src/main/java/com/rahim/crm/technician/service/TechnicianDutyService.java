
package com.rahim.crm.technician.service;

import com.rahim.crm.Security.CustomUserPrincipal;
import com.rahim.crm.auth.UserRepository;
import com.rahim.crm.complaint.entity.ComplaintStatus;
import com.rahim.crm.complaint.repository.ComplaintRepository;
import com.rahim.crm.entity.User;
import com.rahim.crm.technician.dto.TechnicianDutyRequest;
import com.rahim.crm.technician.dto.TechnicianDutyResponse;
import com.rahim.crm.technician.entity.TechnicianAssignment.AssignmentStatus;
import com.rahim.crm.technician.entity.TechnicianDutySession;
import com.rahim.crm.technician.entity.TechnicianDutySession.DutyStatus;
import com.rahim.crm.technician.entity.TechnicianLocation;
import com.rahim.crm.technician.repository.TechnicianAssignmentRepository;
import com.rahim.crm.technician.repository.TechnicianDutySessionRepository;
import com.rahim.crm.technician.repository.TechnicianLocationRepository;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class TechnicianDutyService {

    private final TechnicianDutySessionRepository dutyRepository;
    private final UserRepository userRepository;
    private final ComplaintRepository complaintRepository;
    private final TechnicianAssignmentRepository assignmentRepository;
    private final TechnicianLocationRepository locationRepository;

    private static final List<ComplaintStatus> INACTIVE_STATUSES =
            List.of(
                    ComplaintStatus.RESOLVED,
                    ComplaintStatus.CLOSED
            );

    public TechnicianDutyService(
            TechnicianDutySessionRepository dutyRepository,
            UserRepository userRepository,
            ComplaintRepository complaintRepository,
            TechnicianAssignmentRepository assignmentRepository,
            TechnicianLocationRepository locationRepository
    ) {
        this.dutyRepository = dutyRepository;
        this.userRepository = userRepository;
        this.complaintRepository = complaintRepository;
        this.assignmentRepository = assignmentRepository;
        this.locationRepository = locationRepository;
    }

    // Start duty

    @Transactional
    public TechnicianDutyResponse startDuty(TechnicianDutyRequest request) {

        Long technicianId = getAuthenticatedTechnicianId();

        User technician = userRepository.findById(technicianId)
                .orElseThrow(() ->
                        new IllegalStateException("Technician account not found")
                );

        Optional<TechnicianDutySession> existingLocked =
                dutyRepository.findActiveSessionForUpdate(technicianId);

        if (existingLocked.isPresent()) {
            throw new IllegalStateException(
                    "You already have an active duty session. " +
                            "End your current session before starting a new one."
            );
        }

        TechnicianDutySession session = new TechnicianDutySession();
        session.setTechnician(technician);
        session.setStartLatitude(request.getLatitude());
        session.setStartLongitude(request.getLongitude());
        session.setStatus(DutyStatus.ACTIVE);

        TechnicianDutySession savedSession = dutyRepository.save(session);

        // Seed initial GPS location from duty start so the technician is
        // immediately discoverable by distance-based auto-assignment.
        TechnicianLocation initialLocation = new TechnicianLocation();
        initialLocation.setTechnician(technician);
        initialLocation.setDutySession(savedSession);
        initialLocation.setLatitude(request.getLatitude());
        initialLocation.setLongitude(request.getLongitude());
        locationRepository.save(initialLocation);

        return toResponse(savedSession);
    }

    // End duty

    @Transactional
    public TechnicianDutyResponse endDuty(TechnicianDutyRequest request) {

        Long technicianId = getAuthenticatedTechnicianId();

        TechnicianDutySession session = dutyRepository
                .findFirstByTechnician_IdAndStatus(
                        technicianId,
                        DutyStatus.ACTIVE
                )
                .orElseThrow(() ->
                        new IllegalStateException("No active duty session found")
                );

        // Guard 1: Cannot end duty with a pending assignment offer.

        boolean hasPendingAssignment =
                assignmentRepository.existsByTechnician_IdAndStatus(
                        technicianId,
                        AssignmentStatus.PENDING
                );

        if (hasPendingAssignment) {
            throw new IllegalStateException(
                    "You cannot end your duty session while you have a pending " +
                            "assignment offer. Please accept or reject the offer first."
            );
        }

        // Guard 2: Cannot end duty with an active complaint.

        boolean hasActiveComplaint =
                complaintRepository.existsByAssignedTechnician_IdAndStatusNotIn(
                        technicianId,
                        INACTIVE_STATUSES
                );

        if (hasActiveComplaint) {
            throw new IllegalStateException(
                    "You cannot end your duty session while you have an active " +
                            "complaint assigned. Please resolve your complaint first."
            );
        }

        // All guards passed.

        session.setEndLatitude(request.getLatitude());
        session.setEndLongitude(request.getLongitude());
        session.setEndedAt(LocalDateTime.now());
        session.setStatus(DutyStatus.ENDED);

        return toResponse(dutyRepository.save(session));
    }

    // Get current duty status

    @Transactional(readOnly = true)
    public Optional<TechnicianDutyResponse> getCurrentDutyStatus() {

        Long technicianId = getAuthenticatedTechnicianId();

        return dutyRepository
                .findFirstByTechnician_IdAndStatus(
                        technicianId,
                        DutyStatus.ACTIVE
                )
                .map(this::toResponse);
    }

    // Helpers

    private Long getAuthenticatedTechnicianId() {

        Authentication auth =
                SecurityContextHolder.getContext().getAuthentication();

        if (auth == null ||
                !(auth.getPrincipal() instanceof CustomUserPrincipal principal)) {
            throw new IllegalStateException("Authentication required");
        }

        return principal.getId();
    }

    private TechnicianDutyResponse toResponse(
            TechnicianDutySession session
    ) {
        return new TechnicianDutyResponse(
                session.getId(),
                session.getStartedAt(),
                session.getEndedAt(),
                session.getStatus()
        );
    }
}
