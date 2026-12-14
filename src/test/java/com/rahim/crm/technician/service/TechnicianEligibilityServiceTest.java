package com.rahim.crm.technician.service;

import com.rahim.crm.auth.UserRepository;
import com.rahim.crm.branch.entity.Branch;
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
import com.rahim.crm.technician.entity.TechnicianDutySession.DutyStatus;
import com.rahim.crm.technician.entity.TechnicianLocation;
import com.rahim.crm.technician.repository.TechnicianAssignmentRepository;
import com.rahim.crm.technician.repository.TechnicianDutySessionRepository;
import com.rahim.crm.technician.repository.TechnicianLocationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TechnicianEligibilityServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private ComplaintRepository complaintRepository;
    @Mock private ComplaintHistoryRepository historyRepository;
    @Mock private TechnicianAssignmentRepository assignmentRepository;
    @Mock private TechnicianDutySessionRepository dutySessionRepository;
    @Mock private TechnicianLocationRepository locationRepository;
    @Spy  private TechnicianScoringService scoringService = new TechnicianScoringService(null);

    @InjectMocks
    private TechnicianEligibilityService eligibilityService;

    private Branch branch;
    private Complaint complaint;

    @BeforeEach
    void setUp() {
        branch = new Branch();
        ReflectionTestUtils.setField(branch, "id", 10L);

        complaint = new Complaint();
        ReflectionTestUtils.setField(complaint, "id", 100L);
        complaint.setBranch(branch);
        complaint.setStatus(ComplaintStatus.OPEN);
        complaint.setServiceLatitude(23.8100);
        complaint.setServiceLongitude(90.4100);

        scoringService = new TechnicianScoringService(assignmentRepository);
        ReflectionTestUtils.setField(eligibilityService, "scoringService", scoringService);
    }

    private User makeTech(Long id, String name, boolean enabled) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        u.setName(name);
        u.setRole(Role.TECHNICIAN);
        u.setBranch(branch);
        u.setEnabled(enabled);
        return u;
    }

    private TechnicianDutySession makeSession(Long id, User tech) {
        TechnicianDutySession s = new TechnicianDutySession();
        ReflectionTestUtils.setField(s, "id", id);
        s.setTechnician(tech);
        s.setStatus(DutyStatus.ACTIVE);
        return s;
    }

    private TechnicianLocation makeLoc(TechnicianDutySession session, double lat, double lon, int ageSeconds) {
        TechnicianLocation l = new TechnicianLocation();
        l.setDutySession(session);
        l.setTechnician(session.getTechnician());
        l.setLatitude(lat);
        l.setLongitude(lon);
        l.setRecordedAt(LocalDateTime.now().minusSeconds(ageSeconds));
        return l;
    }

    @Test
    void findEligibleTechnicians_filtersOutIneligibleAndRanksNearestHighest() {
        User disabledTech = makeTech(1L, "Disabled", false);
        User attemptedTech = makeTech(2L, "Attempted", true);
        User busyTech = makeTech(3L, "Busy", true);
        User pendingTech = makeTech(4L, "Pending", true);
        User offDutyTech = makeTech(5L, "OffDuty", true);
        User staleGpsTech = makeTech(6L, "StaleGPS", true);
        User farTech = makeTech(7L, "FarEligible", true);
        User nearTech = makeTech(8L, "NearEligible", true);

        TechnicianDutySession busySession = makeSession(13L, busyTech);
        TechnicianDutySession pendingSession = makeSession(14L, pendingTech);
        TechnicianDutySession staleSession = makeSession(16L, staleGpsTech);
        TechnicianDutySession farSession = makeSession(17L, farTech);
        TechnicianDutySession nearSession = makeSession(18L, nearTech);

        TechnicianAssignment prevAttempt = new TechnicianAssignment();
        prevAttempt.setTechnician(attemptedTech);
        prevAttempt.setAssignedAt(LocalDateTime.now().minusMinutes(5));

        when(historyRepository.findByComplaint_IdOrderByCreatedAtAsc(100L)).thenReturn(List.of());
        when(assignmentRepository.findAllByComplaint_IdOrderByAssignedAtAsc(100L)).thenReturn(List.of(prevAttempt));
        when(userRepository.findAllByBranch_IdAndRole(10L, Role.TECHNICIAN))
                .thenReturn(List.of(disabledTech, attemptedTech, busyTech, pendingTech, offDutyTech, staleGpsTech, farTech, nearTech));

        when(complaintRepository.findTechnicianIdsWithActiveComplaints(anyCollection(), anyList()))
                .thenReturn(Set.of(3L));
        when(assignmentRepository.findTechnicianIdsByStatus(anyCollection(), eq(AssignmentStatus.PENDING)))
                .thenReturn(Set.of(4L));
        when(dutySessionRepository.findAllByTechnicianIdsAndStatus(anyCollection(), eq(DutyStatus.ACTIVE)))
                .thenReturn(List.of(busySession, pendingSession, staleSession, farSession, nearSession));
        when(locationRepository.findAllByDutySessionIdsOrderByRecordedAtDesc(anyCollection()))
                .thenReturn(List.of(
                        makeLoc(staleSession, 23.8101, 90.4101, 180), // stale (> 120s)
                        makeLoc(farSession, 23.9000, 90.5000, 10),    // fresh but far
                        makeLoc(nearSession, 23.8102, 90.4102, 10)    // fresh and near
                ));
        when(assignmentRepository.findTechnicianAssignmentStats(eq(AssignmentStatus.ACCEPTED), any(), any()))
                .thenReturn(List.of());

        List<TechnicianCandidate> candidates = eligibilityService.findEligibleTechnicians(complaint);

        assertEquals(2, candidates.size());
        assertEquals(8L, candidates.get(0).getTechnician().getId());
        assertEquals(7L, candidates.get(1).getTechnician().getId());
        assertTrue(candidates.get(0).getSchedulingScore() > candidates.get(1).getSchedulingScore());
    }

    @Test
    void findEligibleTechnicians_reopenedCycleAllowsPreviouslyAttemptedTechnician() {
        User tech = makeTech(8L, "Tech", true);
        TechnicianDutySession session = makeSession(18L, tech);

        ComplaintHistory reopenEvent = new ComplaintHistory();
        reopenEvent.setActionType(ComplaintActionType.COMPLAINT_REOPENED);
        ReflectionTestUtils.setField(reopenEvent, "createdAt", LocalDateTime.now().minusMinutes(1));

        TechnicianAssignment oldAttempt = new TechnicianAssignment();
        oldAttempt.setTechnician(tech);
        oldAttempt.setAssignedAt(LocalDateTime.now().minusMinutes(10));

        when(historyRepository.findByComplaint_IdOrderByCreatedAtAsc(100L)).thenReturn(List.of(reopenEvent));
        when(assignmentRepository.findAllByComplaint_IdOrderByAssignedAtAsc(100L)).thenReturn(List.of(oldAttempt));
        when(userRepository.findAllByBranch_IdAndRole(10L, Role.TECHNICIAN)).thenReturn(List.of(tech));
        when(complaintRepository.findTechnicianIdsWithActiveComplaints(anyCollection(), anyList())).thenReturn(Set.of());
        when(assignmentRepository.findTechnicianIdsByStatus(anyCollection(), eq(AssignmentStatus.PENDING))).thenReturn(Set.of());
        when(dutySessionRepository.findAllByTechnicianIdsAndStatus(anyCollection(), eq(DutyStatus.ACTIVE)))
                .thenReturn(List.of(session));
        when(locationRepository.findAllByDutySessionIdsOrderByRecordedAtDesc(anyCollection()))
                .thenReturn(List.of(makeLoc(session, 23.8102, 90.4102, 5)));
        when(assignmentRepository.findTechnicianAssignmentStats(eq(AssignmentStatus.ACCEPTED), any(), any()))
                .thenReturn(List.of());

        List<TechnicianCandidate> candidates = eligibilityService.findEligibleTechnicians(complaint);

        assertEquals(1, candidates.size());
        assertEquals(8L, candidates.get(0).getTechnician().getId());
    }
}
