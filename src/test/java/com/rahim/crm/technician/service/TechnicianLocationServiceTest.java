package com.rahim.crm.technician.service;

import com.rahim.crm.Security.CustomUserPrincipal;
import com.rahim.crm.auth.UserRepository;
import com.rahim.crm.branch.entity.Branch;
import com.rahim.crm.entity.Role;
import com.rahim.crm.entity.User;
import com.rahim.crm.technician.dto.TechnicianLocationRequest;
import com.rahim.crm.technician.dto.TechnicianLocationResponse;
import com.rahim.crm.technician.entity.TechnicianDutySession;
import com.rahim.crm.technician.entity.TechnicianDutySession.DutyStatus;
import com.rahim.crm.technician.entity.TechnicianLocation;
import com.rahim.crm.technician.repository.TechnicianDutySessionRepository;
import com.rahim.crm.technician.repository.TechnicianLocationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TechnicianLocationServiceTest {

    @Mock private TechnicianDutySessionRepository dutyRepository;
    @Mock private TechnicianLocationRepository locationRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks
    private TechnicianLocationService locationService;

    private Branch branchA;
    private Branch branchB;
    private User admin;
    private User managerA;
    private User techA;
    private User techB;
    private TechnicianDutySession sessionA;
    private TechnicianDutySession sessionB;
    private TechnicianLocation locA;
    private TechnicianLocation locB;

    @BeforeEach
    void setUp() {
        branchA = new Branch();
        ReflectionTestUtils.setField(branchA, "id", 1L);
        branchA.setName("Branch A");

        branchB = new Branch();
        ReflectionTestUtils.setField(branchB, "id", 2L);
        branchB.setName("Branch B");

        admin = makeUser(10L, "Admin", Role.ADMIN, null);
        managerA = makeUser(20L, "Manager A", Role.BRANCH_MANAGER, branchA);
        techA = makeUser(30L, "Tech A", Role.TECHNICIAN, branchA);
        techA.setTechnicianId("TECH-000030");
        techB = makeUser(31L, "Tech B", Role.TECHNICIAN, branchB);
        techB.setTechnicianId("TECH-000031");

        sessionA = new TechnicianDutySession();
        ReflectionTestUtils.setField(sessionA, "id", 100L);
        sessionA.setTechnician(techA);
        sessionA.setStatus(DutyStatus.ACTIVE);

        sessionB = new TechnicianDutySession();
        ReflectionTestUtils.setField(sessionB, "id", 101L);
        sessionB.setTechnician(techB);
        sessionB.setStatus(DutyStatus.ACTIVE);

        locA = new TechnicianLocation();
        locA.setTechnician(techA);
        locA.setDutySession(sessionA);
        locA.setLatitude(23.81);
        locA.setLongitude(90.41);
        locA.setRecordedAt(LocalDateTime.now().minusSeconds(15));

        locB = new TechnicianLocation();
        locB.setTechnician(techB);
        locB.setDutySession(sessionB);
        locB.setLatitude(22.35);
        locB.setLongitude(91.83);
        locB.setRecordedAt(LocalDateTime.now().minusSeconds(180));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private User makeUser(Long id, String name, Role role, Branch branch) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        u.setName(name);
        u.setEmail(name.toLowerCase().replace(" ", "") + "@crm.com");
        u.setPassword("pw");
        u.setRole(role);
        u.setBranch(branch);
        u.setEnabled(true);
        return u;
    }

    private void authenticateAs(User user) {
        CustomUserPrincipal principal = new CustomUserPrincipal(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
    }

    @Test
    void getAllTechnicianLocations_asAdmin_returnsAllBranches() {
        authenticateAs(admin);
        when(userRepository.findAllByRoleAndEnabledTrue(Role.TECHNICIAN)).thenReturn(List.of(techA, techB));
        when(dutyRepository.findAllByTechnicianIdsAndStatus(anyCollection(), eq(DutyStatus.ACTIVE)))
                .thenReturn(List.of(sessionA, sessionB));
        when(locationRepository.findAllByDutySessionIdsOrderByRecordedAtDesc(anyCollection()))
                .thenReturn(List.of(locA, locB));

        List<TechnicianLocationResponse> result = locationService.getAllTechnicianLocations();

        assertEquals(2, result.size());
        assertEquals("Branch A", result.get(0).getBranchName());
        assertFalse(result.get(0).isStale());
        assertEquals("Branch B", result.get(1).getBranchName());
        assertTrue(result.get(1).isStale());
    }

    @Test
    void getAllTechnicianLocations_asBranchManager_returnsOnlyOwnBranchWithoutForbidden() {
        authenticateAs(managerA);
        when(userRepository.findAllByBranch_IdAndRole(1L, Role.TECHNICIAN)).thenReturn(List.of(techA));
        when(dutyRepository.findAllByTechnicianIdsAndStatus(anyCollection(), eq(DutyStatus.ACTIVE)))
                .thenReturn(List.of(sessionA));
        when(locationRepository.findAllByDutySessionIdsOrderByRecordedAtDesc(anyCollection()))
                .thenReturn(List.of(locA));

        List<TechnicianLocationResponse> result = locationService.getAllTechnicianLocations();

        assertEquals(1, result.size());
        assertEquals(30L, result.get(0).getTechnicianId());
        assertEquals("Branch A", result.get(0).getBranchName());
        assertEquals("ACTIVE", result.get(0).getDutyStatus());
    }

    @Test
    void getAllTechnicianLocations_asTechnician_throwsAccessDenied() {
        authenticateAs(techA);
        assertThrows(AccessDeniedException.class, () -> locationService.getAllTechnicianLocations());
    }

    @Test
    void getLatestLocation_crossBranchManager_throwsAccessDenied() {
        authenticateAs(managerA);
        when(userRepository.findById(31L)).thenReturn(Optional.of(techB));

        assertThrows(AccessDeniedException.class, () -> locationService.getLatestLocation(31L));
    }

    @Test
    void updateLocation_asTechnicianOnDuty_savesLocation() {
        authenticateAs(techA);
        when(dutyRepository.findFirstByTechnician_IdAndStatus(30L, DutyStatus.ACTIVE))
                .thenReturn(Optional.of(sessionA));
        when(locationRepository.findFirstByTechnician_IdAndDutySession_IdOrderByRecordedAtDesc(30L, 100L))
                .thenReturn(Optional.empty());

        TechnicianLocationRequest req = new TechnicianLocationRequest();
        req.setLatitude(23.812);
        req.setLongitude(90.415);
        req.setAccuracy(8.0);

        locationService.updateLocation(req);

        verify(locationRepository).save(any(TechnicianLocation.class));
    }
}
