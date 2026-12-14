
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
import com.rahim.crm.technician.entity.TechnicianAssignment;
import com.rahim.crm.technician.entity.TechnicianAssignment.AssignmentStatus;
import com.rahim.crm.technician.entity.TechnicianDutySession;
import com.rahim.crm.technician.entity.TechnicianLocation;
import com.rahim.crm.technician.repository.TechnicianAssignmentRepository;
import com.rahim.crm.technician.repository.TechnicianDutySessionRepository;
import com.rahim.crm.technician.repository.TechnicianLocationRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.rahim.crm.technician.repository.TechnicianAssignmentStats;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class TechnicianEligibilityService {

    private final UserRepository userRepository;
    private final ComplaintRepository complaintRepository;
    private final ComplaintHistoryRepository historyRepository;
    private final TechnicianAssignmentRepository assignmentRepository;
    private final TechnicianDutySessionRepository dutySessionRepository;
    private final TechnicianLocationRepository locationRepository;
    private final TechnicianScoringService scoringService;

    public TechnicianEligibilityService(
            UserRepository userRepository,
            ComplaintRepository complaintRepository,
            ComplaintHistoryRepository historyRepository,
            TechnicianAssignmentRepository assignmentRepository,
            TechnicianDutySessionRepository dutySessionRepository,
            TechnicianLocationRepository locationRepository,
            TechnicianScoringService scoringService
    ) {
        this.userRepository = userRepository;
        this.complaintRepository = complaintRepository;
        this.historyRepository = historyRepository;
        this.assignmentRepository = assignmentRepository;
        this.dutySessionRepository = dutySessionRepository;
        this.locationRepository = locationRepository;
        this.scoringService = scoringService;
    }

    // ---------------------------------------------------------
    // FIND ELIGIBLE TECHNICIANS
    // ---------------------------------------------------------

    public List<TechnicianCandidate> findEligibleTechnicians(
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

        // Exclude technicians already offered this complaint
        // during the current assignment cycle.
        Set<Long> previouslyAttempted =
                findPreviouslyAttemptedTechnicians(complaint);

        List<ComplaintStatus> inactiveStatuses = List.of(
                ComplaintStatus.RESOLVED,
                ComplaintStatus.CLOSED
        );

        List<TechnicianCandidate> candidates = new ArrayList<>();

        // Load technicians only from the complaint's branch.
        List<User> technicians =
                userRepository.findAllByBranch_IdAndRole(
                        branchId,
                        Role.TECHNICIAN
                );

        // Pre-filter enabled technicians not already attempted in this cycle.
        List<User> initialCandidates = new ArrayList<>();
        List<Long> candidateIds = new ArrayList<>();

        for (User technician : technicians) {
            if (!technician.isEnabled()) {
                continue;
            }
            if (previouslyAttempted.contains(technician.getId())) {
                continue;
            }
            initialCandidates.add(technician);
            candidateIds.add(technician.getId());
        }

        if (candidateIds.isEmpty()) {
            return List.of();
        }

        // Bulk-load active complaints, pending offers, active duty sessions, and latest GPS locations (avoids N+1).
        Set<Long> busyTechnicianIds = complaintRepository
                .findTechnicianIdsWithActiveComplaints(candidateIds, inactiveStatuses);

        Set<Long> pendingOfferTechnicianIds = assignmentRepository
                .findTechnicianIdsByStatus(candidateIds, AssignmentStatus.PENDING);

        Map<Long, TechnicianDutySession> activeSessionsByTechId = new HashMap<>();
        List<Long> activeSessionIds = new ArrayList<>();
        for (TechnicianDutySession session : dutySessionRepository
                .findAllByTechnicianIdsAndStatus(candidateIds, TechnicianDutySession.DutyStatus.ACTIVE)) {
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

        LocalDateTime now = LocalDateTime.now();

        for (User technician : initialCandidates) {

            Long techId = technician.getId();

            if (busyTechnicianIds.contains(techId)) {
                continue;
            }

            if (pendingOfferTechnicianIds.contains(techId)) {
                continue;
            }

            TechnicianDutySession activeSession = activeSessionsByTechId.get(techId);
            if (activeSession == null) {
                continue;
            }

            TechnicianLocation latestLocation = latestLocationBySessionId.get(activeSession.getId());
            if (!isFreshValidLocation(latestLocation, now)) {
                continue;
            }

            // Calculate distance between complaint and technician.
            double distanceKm = calculateDistance(
                    complaint.getServiceLatitude(),
                    complaint.getServiceLongitude(),
                    latestLocation.getLatitude(),
                    latestLocation.getLongitude()
            );

            candidates.add(
                    new TechnicianCandidate(
                            technician,
                            activeSession,
                            latestLocation,
                            distanceKm
                    )
            );
        }

        if (candidates.isEmpty()) {
            return List.of();
        }

        // Calculate weighted scores and rank candidates.
        calculateAndSortScores(candidates);

        return candidates;
    }

    // ---------------------------------------------------------
    // ASSIGNMENT CYCLE-AWARE TECHNICIAN EXCLUSION
    // ---------------------------------------------------------

    private Set<Long> findPreviouslyAttemptedTechnicians(
            Complaint complaint
    ) {
        Set<Long> previouslyAttempted = new HashSet<>();

        LocalDateTime latestCycleStart = historyRepository
                .findByComplaint_IdOrderByCreatedAtAsc(complaint.getId())
                .stream()
                .filter(history ->
                        history.getActionType()
                                == ComplaintActionType.COMPLAINT_REOPENED
                                || history.getActionType()
                                == ComplaintActionType.APPEAL_ACCEPTED
                )
                .map(ComplaintHistory::getCreatedAt)
                .max(Comparator.naturalOrder())
                .orElse(null);

        List<TechnicianAssignment> previousAssignments =
                assignmentRepository
                        .findAllByComplaint_IdOrderByAssignedAtAsc(
                                complaint.getId()
                        );

        for (TechnicianAssignment assignment : previousAssignments) {

            boolean attemptedInCurrentCycle =
                    latestCycleStart == null
                            || !assignment.getAssignedAt()
                            .isBefore(latestCycleStart);

            if (attemptedInCurrentCycle) {
                previouslyAttempted.add(
                        assignment.getTechnician().getId()
                );
            }
        }

        return previouslyAttempted;
    }

    // ---------------------------------------------------------
    // FRESH GPS LOCATION VALIDATION
    // ---------------------------------------------------------

    private boolean isFreshValidLocation(TechnicianLocation location, LocalDateTime now) {
        if (location == null
                || location.getRecordedAt() == null
                || location.getLatitude() == null
                || location.getLongitude() == null
                || location.getLatitude() < -90.0
                || location.getLatitude() > 90.0
                || location.getLongitude() < -180.0
                || location.getLongitude() > 180.0) {
            return false;
        }

        long age = Duration.between(location.getRecordedAt(), now).toSeconds();
        return age >= 0 && age <= TechnicianLocationService.STALE_THRESHOLD_SECONDS;
    }

    // ---------------------------------------------------------
    // DISTANCE CALCULATION - HAVERSINE FORMULA
    // ---------------------------------------------------------

    private double calculateDistance(
            double lat1,
            double lon1,
            double lat2,
            double lon2
    ) {
        final double EARTH_RADIUS_KM = 6371.0;

        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);

        double a = Math.sin(latDistance / 2)
                * Math.sin(latDistance / 2)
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

    // ---------------------------------------------------------
    // WEIGHTED SCHEDULING AND RANKING
    // ---------------------------------------------------------

    private void calculateAndSortScores(
            List<TechnicianCandidate> candidates
    ) {
        double maxDistance = candidates.stream()
                .mapToDouble(TechnicianCandidate::getDistanceKm)
                .max()
                .orElse(0.0);

        // Fetch assignment statistics once for all technicians
        Map<Long, TechnicianAssignmentStats> statsMap =
                scoringService.getAssignmentStatsForAllTechnicians();

        for (TechnicianCandidate candidate : candidates) {

            double score = scoringService.calculateScore(
                    candidate.getTechnician(),
                    candidate.getDistanceKm(),
                    maxDistance,
                    statsMap
            );

            candidate.setSchedulingScore(score);
        }

        // Highest score first
        candidates.sort(
                Comparator.comparingDouble(
                        TechnicianCandidate::getSchedulingScore
                ).reversed()
        );
    }
}
