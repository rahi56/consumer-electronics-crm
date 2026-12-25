package com.rahim.crm.technician.service;

import com.rahim.crm.Security.CustomUserPrincipal;
import com.rahim.crm.auth.UserRepository;
import com.rahim.crm.entity.Role;
import com.rahim.crm.entity.User;
import com.rahim.crm.technician.dto.TechnicianLocationHistoryResponse;
import com.rahim.crm.technician.dto.TechnicianLocationRequest;
import com.rahim.crm.technician.dto.TechnicianLocationResponse;
import com.rahim.crm.technician.entity.TechnicianDutySession;
import com.rahim.crm.technician.entity.TechnicianDutySession.DutyStatus;
import com.rahim.crm.technician.entity.TechnicianLocation;
import com.rahim.crm.technician.repository.TechnicianDutySessionRepository;
import com.rahim.crm.technician.repository.TechnicianLocationRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class TechnicianLocationService {

    /**
     * Maximum GPS age (seconds) before a location is considered stale.
     * The automatic assignment engine must reject technicians with stale GPS.
     */
    public static final long STALE_THRESHOLD_SECONDS = 120; // 2 minutes

    /**
     * Minimum time (seconds) between accepted GPS updates from the same
     * technician in the same duty session.  Prevents flooding the database
     * with identical or near-identical coordinates.
     */
    private static final long THROTTLE_SECONDS = 20;

    private final TechnicianDutySessionRepository dutyRepository;
    private final TechnicianLocationRepository locationRepository;
    private final UserRepository userRepository;

    public TechnicianLocationService(
            TechnicianDutySessionRepository dutyRepository,
            TechnicianLocationRepository locationRepository,
            UserRepository userRepository
    ) {
        this.dutyRepository = dutyRepository;
        this.locationRepository = locationRepository;
        this.userRepository = userRepository;
    }

    // Admin / Branch Manager: get latest locations of accessible technicians
    @Transactional(readOnly = true)
    public List<TechnicianLocationResponse> getAllTechnicianLocations() {

        Long requesterId = getAuthenticatedUserId();

        User requester = userRepository.findById(requesterId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Authenticated user not found in database"
                        )
                );

        if (requester.getRole() != Role.ADMIN
                && requester.getRole() != Role.BRANCH_MANAGER) {
            throw new AccessDeniedException(
                    "You do not have permission to view technician locations"
            );
        }

        List<User> technicians;
        if (requester.getRole() == Role.ADMIN) {
            technicians = userRepository.findAllByRoleAndEnabledTrue(Role.TECHNICIAN);
        } else {
            if (requester.getBranch() == null) {
                throw new AccessDeniedException(
                        "Your account is not assigned to any branch"
                );
            }
            technicians = userRepository
                    .findAllByBranch_IdAndRole(requester.getBranch().getId(), Role.TECHNICIAN)
                    .stream()
                    .filter(User::isEnabled)
                    .toList();
        }

        if (technicians.isEmpty()) {
            return List.of();
        }

        List<Long> techIds = technicians.stream().map(User::getId).toList();

        Map<Long, TechnicianDutySession> activeSessionsByTechId = new HashMap<>();
        List<Long> activeSessionIds = new ArrayList<>();
        for (TechnicianDutySession session : dutyRepository
                .findAllByTechnicianIdsAndStatus(techIds, DutyStatus.ACTIVE)) {
            Long techId = session.getTechnician().getId();
            if (activeSessionsByTechId.putIfAbsent(techId, session) == null) {
                activeSessionIds.add(session.getId());
            }
        }

        if (activeSessionIds.isEmpty()) {
            return List.of();
        }

        Map<Long, TechnicianLocation> latestLocationBySessionId = new HashMap<>();
        for (TechnicianLocation location : locationRepository
                .findAllByDutySessionIdsOrderByRecordedAtDesc(activeSessionIds)) {
            latestLocationBySessionId.putIfAbsent(location.getDutySession().getId(), location);
        }

        List<TechnicianLocationResponse> responses = new ArrayList<>();

        for (User technician : technicians) {
            TechnicianDutySession session = activeSessionsByTechId.get(technician.getId());
            if (session == null) {
                continue;
            }

            TechnicianLocation latestLocation = latestLocationBySessionId.get(session.getId());
            if (latestLocation == null) {
                continue;
            }

            responses.add(toResponse(technician, session, latestLocation));
        }

        return responses;
    }
    // ── Technician: submit a GPS update ──────────────────────────────────────

    /**
     * Accepts a GPS fix from an authenticated TECHNICIAN.
     *
     * Guards:
     *  1. Caller must be TECHNICIAN (defence-in-depth; @PreAuthorize also covers this).
     *  2. Active duty session must exist.
     *  3. Throttle: if the last fix for this session was < THROTTLE_SECONDS ago,
     *     the update is silently accepted without a DB write (idempotent, not an error).
     */
    @Transactional
    public void updateLocation(TechnicianLocationRequest request) {

        Long technicianId = getAuthenticatedUserId();

        User technician = userRepository.findById(technicianId)
                .orElseThrow(() ->
                        new IllegalStateException("Technician account not found")
                );

        if (technician.getRole() != Role.TECHNICIAN) {
            throw new AccessDeniedException(
                    "Only technicians can update their location"
            );
        }

        TechnicianDutySession activeSession = dutyRepository
                .findFirstByTechnician_IdAndStatus(technicianId, DutyStatus.ACTIVE)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "You must start a duty session before updating your location"
                        )
                );

        // Throttle check: skip write if last fix is too recent
        Optional<TechnicianLocation> lastFix =
                locationRepository
                        .findFirstByTechnician_IdAndDutySession_IdOrderByRecordedAtDesc(
                                technicianId,
                                activeSession.getId()
                        );

        if (lastFix.isPresent()) {
            long secondsSinceLast = Duration.between(
                    lastFix.get().getRecordedAt(),
                    LocalDateTime.now()
            ).toSeconds();

            if (secondsSinceLast < THROTTLE_SECONDS) {
                // Too soon — silently ignore (not an error for the client)
                return;
            }
        }

        TechnicianLocation location = new TechnicianLocation();
        location.setTechnician(technician);
        location.setDutySession(activeSession);
        location.setLatitude(request.getLatitude());
        location.setLongitude(request.getLongitude());
        location.setAccuracy(request.getAccuracy());

        locationRepository.save(location);
    }

    // ── Manager / Admin: get latest location ─────────────────────────────────

    /**
     * Returns the most recent GPS fix for the given technician
     * within their current active duty session.
     *
     * Access rules:
     *   ADMIN          → any technician
     *   BRANCH_MANAGER → only technicians in their own branch
     *
     * Returns Optional.empty() when the technician is off duty or has no fix yet.
     */
    @Transactional(readOnly = true)
    public Optional<TechnicianLocationResponse> getLatestLocation(
            Long technicianId
    ) {
        Long requesterId = getAuthenticatedUserId();

        User requester = userRepository.findById(requesterId)
                .orElseThrow(() ->
                        new IllegalStateException("Authenticated user not found in database")
                );

        User technician = userRepository.findById(technicianId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Technician not found")
                );

        if (technician.getRole() != Role.TECHNICIAN) {
            throw new IllegalArgumentException(
                    "The requested user is not a technician"
            );
        }

        if (!technician.isEnabled()) {
            throw new IllegalArgumentException(
                    "The requested technician account is disabled"
            );
        }

        enforceLocationAccess(requester, technician);

        Optional<TechnicianDutySession> activeDuty =
                dutyRepository.findFirstByTechnician_IdAndStatus(
                        technicianId, DutyStatus.ACTIVE
                );

        if (activeDuty.isEmpty()) {
            return Optional.empty();
        }

        TechnicianDutySession session = activeDuty.get();

        return locationRepository
                .findFirstByDutySession_IdOrderByRecordedAtDesc(session.getId())
                .map(loc -> toResponse(technician, session, loc));
    }

    // ── Manager / Admin: paginated GPS history for a duty session ─────────────

    /**
     * Returns a paginated list of GPS fixes for a specific duty session,
     * newest first.
     *
     * The caller must be ADMIN or the branch's BRANCH_MANAGER.
     * The duty session must belong to the requested technician.
     *
     * Example: GET /api/technicians/location/{technicianId}/history?sessionId=42&page=0&size=50
     */
    @Transactional(readOnly = true)
    public Page<TechnicianLocationHistoryResponse> getLocationHistory(
            Long technicianId,
            Long dutySessionId,
            Pageable pageable
    ) {
        Long requesterId = getAuthenticatedUserId();

        User requester = userRepository.findById(requesterId)
                .orElseThrow(() ->
                        new IllegalStateException("Authenticated user not found in database")
                );

        User technician = userRepository.findById(technicianId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Technician not found")
                );

        if (technician.getRole() != Role.TECHNICIAN) {
            throw new IllegalArgumentException(
                    "The requested user is not a technician"
            );
        }

        enforceLocationAccess(requester, technician);

        // Verify the duty session belongs to this technician
        TechnicianDutySession session = dutyRepository.findById(dutySessionId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Duty session not found")
                );

        if (!session.getTechnician().getId().equals(technicianId)) {
            throw new AccessDeniedException(
                    "This duty session does not belong to the requested technician"
            );
        }

        return locationRepository
                .findByDutySession_IdOrderByRecordedAtDesc(dutySessionId, pageable)
                .map(loc -> new TechnicianLocationHistoryResponse(
                        loc.getId(),
                        loc.getLatitude(),
                        loc.getLongitude(),
                        loc.getAccuracy(),
                        loc.getRecordedAt()
                ));
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private void enforceLocationAccess(User requester, User technician) {

        Role role = requester.getRole();

        if (role == Role.ADMIN) return;

        if (role == Role.BRANCH_MANAGER) {

            if (requester.getBranch() == null) {
                throw new AccessDeniedException(
                        "Your account is not assigned to any branch"
                );
            }
            if (technician.getBranch() == null) {
                throw new AccessDeniedException(
                        "The technician is not assigned to any branch"
                );
            }
            if (!requester.getBranch().getId().equals(technician.getBranch().getId())) {
                throw new AccessDeniedException(
                        "You can only view technicians from your own branch"
                );
            }
            return;
        }

        throw new AccessDeniedException(
                "You do not have permission to view technician locations"
        );
    }

    private TechnicianLocationResponse toResponse(
            User technician,
            TechnicianDutySession session,
            TechnicianLocation location
    ) {
        long ageSeconds = Duration.between(
                location.getRecordedAt(),
                LocalDateTime.now()
        ).toSeconds();

        boolean stale = ageSeconds > STALE_THRESHOLD_SECONDS;

        return new TechnicianLocationResponse(
                technician.getId(),
                technician.getName(),
                technician.getTechnicianId(),
                technician.getBranch() != null ? technician.getBranch().getId() : null,
                technician.getBranch() != null ? technician.getBranch().getName() : null,
                session.getId(),
                session.getStatus().name(),
                location.getLatitude(),
                location.getLongitude(),
                location.getAccuracy(),
                location.getRecordedAt(),
                ageSeconds,
                stale
        );
    }

    private Long getAuthenticatedUserId() {

        Authentication auth =
                SecurityContextHolder.getContext().getAuthentication();

        if (auth == null
                || !(auth.getPrincipal() instanceof CustomUserPrincipal principal)) {
            throw new IllegalStateException("Authentication required");
        }

        return principal.getId();
    }
}
