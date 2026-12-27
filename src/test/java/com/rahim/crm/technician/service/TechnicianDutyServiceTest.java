package com.rahim.crm.technician.service;

import com.rahim.crm.Security.CustomUserPrincipal;
import com.rahim.crm.auth.UserRepository;
import com.rahim.crm.complaint.repository.ComplaintRepository;
import com.rahim.crm.entity.Role;
import com.rahim.crm.entity.User;
import com.rahim.crm.technician.dto.TechnicianDutyRequest;
import com.rahim.crm.technician.dto.TechnicianDutyResponse;
import com.rahim.crm.technician.entity.TechnicianAssignment.AssignmentStatus;
import com.rahim.crm.technician.entity.TechnicianDutySession;
import com.rahim.crm.technician.entity.TechnicianDutySession.DutyStatus;
import com.rahim.crm.technician.repository.TechnicianAssignmentRepository;
import com.rahim.crm.technician.repository.TechnicianDutySessionRepository;
import com.rahim.crm.technician.repository.TechnicianLocationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TechnicianDutyServiceTest {

    @Mock private TechnicianDutySessionRepository dutyRepository;
    @Mock private UserRepository userRepository;
    @Mock private ComplaintRepository complaintRepository;
    @Mock private TechnicianAssignmentRepository assignmentRepository;
    @Mock private TechnicianLocationRepository locationRepository;

    @InjectMocks
    private TechnicianDutyService dutyService;

    private User technician;
    private TechnicianDutyRequest request;

    @BeforeEach
    void setUp() {
        technician = new User();
        ReflectionTestUtils.setField(technician, "id", 30L);
        technician.setEmail("tech@crm.com");
        technician.setPassword("hashed");
        technician.setRole(Role.TECHNICIAN);
        technician.setEnabled(true);

        CustomUserPrincipal principal = new CustomUserPrincipal(technician);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );

        request = new TechnicianDutyRequest();
        request.setLatitude(23.81);
        request.setLongitude(90.41);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void startDuty_success() {
        when(userRepository.findById(30L)).thenReturn(Optional.of(technician));
        when(dutyRepository.findActiveSessionForUpdate(30L)).thenReturn(Optional.empty());
        when(dutyRepository.save(any(TechnicianDutySession.class))).thenAnswer(inv -> {
            TechnicianDutySession s = inv.getArgument(0);
            ReflectionTestUtils.setField(s, "id", 1L);
            return s;
        });

        TechnicianDutyResponse response = dutyService.startDuty(request);

        assertEquals(1L, response.getSessionId());
        assertEquals(DutyStatus.ACTIVE, response.getStatus());
    }

    @Test
    void startDuty_alreadyActive_throwsIllegalState() {
        when(userRepository.findById(30L)).thenReturn(Optional.of(technician));
        when(dutyRepository.findActiveSessionForUpdate(30L))
                .thenReturn(Optional.of(new TechnicianDutySession()));

        assertThrows(IllegalStateException.class, () -> dutyService.startDuty(request));
    }

    @Test
    void endDuty_pendingOffer_throwsIllegalState() {
        when(dutyRepository.findActiveSessionForUpdate(30L))
                .thenReturn(Optional.of(new TechnicianDutySession()));
        when(assignmentRepository.existsByTechnician_IdAndStatus(30L, AssignmentStatus.PENDING))
                .thenReturn(true);

        assertThrows(IllegalStateException.class, () -> dutyService.endDuty(request));
    }

    @Test
    void endDuty_activeComplaint_throwsIllegalState() {
        when(dutyRepository.findActiveSessionForUpdate(30L))
                .thenReturn(Optional.of(new TechnicianDutySession()));
        when(assignmentRepository.existsByTechnician_IdAndStatus(30L, AssignmentStatus.PENDING))
                .thenReturn(false);
        when(complaintRepository.existsByAssignedTechnician_IdAndStatusNotIn(eq(30L), any(List.class)))
                .thenReturn(true);

        assertThrows(IllegalStateException.class, () -> dutyService.endDuty(request));
    }

    @Test
    void endDuty_noActiveSession_throwsIllegalState() {
        when(dutyRepository.findActiveSessionForUpdate(30L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class, () -> dutyService.endDuty(request));
    }

    @Test
    void endDuty_success() {
        TechnicianDutySession session = new TechnicianDutySession();
        ReflectionTestUtils.setField(session, "id", 1L);
        session.setStatus(DutyStatus.ACTIVE);

        when(dutyRepository.findActiveSessionForUpdate(30L))
                .thenReturn(Optional.of(session));
        when(assignmentRepository.existsByTechnician_IdAndStatus(30L, AssignmentStatus.PENDING))
                .thenReturn(false);
        when(complaintRepository.existsByAssignedTechnician_IdAndStatusNotIn(eq(30L), any(List.class)))
                .thenReturn(false);
        when(dutyRepository.save(any(TechnicianDutySession.class))).thenAnswer(inv -> inv.getArgument(0));

        TechnicianDutyResponse response = dutyService.endDuty(request);

        assertEquals(DutyStatus.ENDED, response.getStatus());
        assertNotNull(response.getEndedAt());
    }
}
