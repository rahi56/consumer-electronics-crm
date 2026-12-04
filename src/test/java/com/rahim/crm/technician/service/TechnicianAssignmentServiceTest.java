package com.rahim.crm.technician.service;

import com.rahim.crm.auth.UserRepository;
import com.rahim.crm.branch.entity.Branch;
import com.rahim.crm.complaint.entity.Complaint;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TechnicianAssignmentServiceTest {

    @Mock private TechnicianAssignmentRepository assignmentRepository;
    @Mock private TechnicianDutySessionRepository dutySessionRepository;
    @Mock private TechnicianLocationRepository locationRepository;
    @Mock private ComplaintRepository complaintRepository;
    @Mock private ComplaintHistoryRepository historyRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks
    private TechnicianAssignmentService assignmentService;

    private Branch branch;
    private User manager;
    private User technician;
    private TechnicianDutySession dutySession;
    private Complaint complaint;
    private TechnicianAssignment assignment;

    @BeforeEach
    void setUp() {
        branch = new Branch();
        ReflectionTestUtils.setField(branch, "id", 10L);

        manager = new User();
        ReflectionTestUtils.setField(manager, "id", 20L);
        manager.setRole(Role.BRANCH_MANAGER);

        technician = new User();
        ReflectionTestUtils.setField(technician, "id", 30L);
        technician.setName("Tech One");
        technician.setRole(Role.TECHNICIAN);
        technician.setBranch(branch);
        technician.setEnabled(true);

        dutySession = new TechnicianDutySession();
        ReflectionTestUtils.setField(dutySession, "id", 5L);

        complaint = new Complaint();
        ReflectionTestUtils.setField(complaint, "id", 100L);
        complaint.setBranch(branch);
        complaint.setAssignedManager(manager);
        complaint.setStatus(ComplaintStatus.OPEN);
        complaint.setServiceLatitude(23.81);
        complaint.setServiceLongitude(90.41);

        assignment = new TechnicianAssignment();
        ReflectionTestUtils.setField(assignment, "id", 77L);
        assignment.setComplaint(complaint);
        assignment.setTechnician(technician);
        assignment.setDutySession(dutySession);
        assignment.setStatus(AssignmentStatus.PENDING);
        assignment.setAssignedAt(LocalDateTime.now().minusMinutes(1));
        assignment.setResponseDeadline(LocalDateTime.now().plusMinutes(4));
    }

    @Test
    void acceptAssignment_success() {
        when(assignmentRepository.findByIdForUpdate(77L)).thenReturn(Optional.of(assignment));
        when(complaintRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(complaint));
        when(userRepository.findByIdForUpdate(30L)).thenReturn(Optional.of(technician));
        when(dutySessionRepository.findActiveSessionForUpdate(30L)).thenReturn(Optional.of(dutySession));
        when(complaintRepository.existsByAssignedTechnician_IdAndStatusNotIn(eq(30L), anyList()))
                .thenReturn(false);

        TechnicianAssignment result = assignmentService.acceptAssignment(77L, 30L);

        assertEquals(AssignmentStatus.ACCEPTED, result.getStatus());
        assertEquals(technician, complaint.getAssignedTechnician());
        verify(complaintRepository).save(complaint);
    }

    @Test
    void acceptAssignment_wrongTechnician_throwsIllegalState() {
        when(assignmentRepository.findByIdForUpdate(77L)).thenReturn(Optional.of(assignment));

        assertThrows(IllegalStateException.class, () -> assignmentService.acceptAssignment(77L, 999L));
    }

    @Test
    void acceptAssignment_overdue_expiresOffer() {
        assignment.setResponseDeadline(LocalDateTime.now().minusSeconds(10));
        when(assignmentRepository.findByIdForUpdate(77L)).thenReturn(Optional.of(assignment));
        when(complaintRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(complaint));
        when(assignmentRepository.findAllByComplaint_IdOrderByAssignedAtAsc(100L)).thenReturn(List.of(assignment));
        when(userRepository.findAllByBranch_IdAndRole(10L, Role.TECHNICIAN)).thenReturn(List.of());

        TechnicianAssignment result = assignmentService.acceptAssignment(77L, 30L);

        assertEquals(AssignmentStatus.EXPIRED, result.getStatus());
        assertNull(complaint.getAssignedTechnician());
    }

    @Test
    void rejectAssignment_marksRejectedAndRetriesNextTechnician() {
        when(assignmentRepository.findByIdForUpdate(77L)).thenReturn(Optional.of(assignment));
        when(complaintRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(complaint));
        when(assignmentRepository.findAllByComplaint_IdOrderByAssignedAtAsc(100L)).thenReturn(List.of(assignment));
        when(userRepository.findAllByBranch_IdAndRole(10L, Role.TECHNICIAN)).thenReturn(List.of());

        TechnicianAssignment result = assignmentService.rejectAssignment(77L, 30L);

        assertEquals(AssignmentStatus.REJECTED, result.getStatus());
        assertNotNull(result.getRespondedAt());
        verify(assignmentRepository).saveAndFlush(assignment);
    }

    @Test
    void createAssignmentOffer_selectsNearestEligibleTechnician() {
        User farTech = new User();
        ReflectionTestUtils.setField(farTech, "id", 31L);
        farTech.setName("Far Tech");
        farTech.setRole(Role.TECHNICIAN);
        farTech.setBranch(branch);
        farTech.setEnabled(true);

        TechnicianDutySession farSession = new TechnicianDutySession();
        ReflectionTestUtils.setField(farSession, "id", 6L);

        TechnicianLocation nearLoc = new TechnicianLocation();
        nearLoc.setLatitude(23.8105);
        nearLoc.setLongitude(90.4105);
        nearLoc.setRecordedAt(LocalDateTime.now().minusSeconds(10));

        TechnicianLocation farLoc = new TechnicianLocation();
        farLoc.setLatitude(23.9000);
        farLoc.setLongitude(90.5000);
        farLoc.setRecordedAt(LocalDateTime.now().minusSeconds(10));

        when(complaintRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(complaint));
        when(assignmentRepository.existsByComplaint_IdAndStatus(100L, AssignmentStatus.PENDING)).thenReturn(false);
        when(assignmentRepository.findAllByComplaint_IdOrderByAssignedAtAsc(100L)).thenReturn(List.of());
        when(userRepository.findAllByBranch_IdAndRole(10L, Role.TECHNICIAN)).thenReturn(List.of(farTech, technician));
        when(complaintRepository.existsByAssignedTechnician_IdAndStatusNotIn(any(), anyList())).thenReturn(false);
        when(assignmentRepository.existsByTechnician_IdAndStatus(any(), eq(AssignmentStatus.PENDING))).thenReturn(false);
        when(dutySessionRepository.findFirstByTechnician_IdAndStatus(31L, TechnicianDutySession.DutyStatus.ACTIVE))
                .thenReturn(Optional.of(farSession));
        when(dutySessionRepository.findFirstByTechnician_IdAndStatus(30L, TechnicianDutySession.DutyStatus.ACTIVE))
                .thenReturn(Optional.of(dutySession));
        when(locationRepository.findFirstByTechnician_IdAndDutySession_IdOrderByRecordedAtDesc(31L, 6L))
                .thenReturn(Optional.of(farLoc));
        when(locationRepository.findFirstByTechnician_IdAndDutySession_IdOrderByRecordedAtDesc(30L, 5L))
                .thenReturn(Optional.of(nearLoc));
        when(userRepository.findByIdForUpdate(30L)).thenReturn(Optional.of(technician));
        when(assignmentRepository.save(any(TechnicianAssignment.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<TechnicianAssignment> offer = assignmentService.createAssignmentOffer(100L);

        assertTrue(offer.isPresent());
        assertEquals(30L, offer.get().getTechnician().getId());
        assertEquals(AssignmentStatus.PENDING, offer.get().getStatus());
    }

    @Test
    void expireAssignment_overdue_marksExpiredAndRetries() {
        assignment.setResponseDeadline(LocalDateTime.now().minusSeconds(30));
        when(assignmentRepository.findByIdForUpdate(77L)).thenReturn(Optional.of(assignment));
        when(complaintRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(complaint));
        when(assignmentRepository.findAllByComplaint_IdOrderByAssignedAtAsc(100L)).thenReturn(List.of(assignment));
        when(userRepository.findAllByBranch_IdAndRole(10L, Role.TECHNICIAN)).thenReturn(List.of());

        assignmentService.expireAssignment(77L);

        assertEquals(AssignmentStatus.EXPIRED, assignment.getStatus());
        verify(assignmentRepository).saveAndFlush(assignment);
    }

    @Test
    void expireAssignment_notOverdue_doesNothing() {
        assignment.setResponseDeadline(LocalDateTime.now().plusMinutes(3));
        when(assignmentRepository.findByIdForUpdate(77L)).thenReturn(Optional.of(assignment));

        assignmentService.expireAssignment(77L);

        assertEquals(AssignmentStatus.PENDING, assignment.getStatus());
        verify(assignmentRepository, never()).saveAndFlush(any());
    }
}
