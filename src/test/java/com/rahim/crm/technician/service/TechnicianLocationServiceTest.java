package com.rahim.crm.technician.service;

import com.rahim.crm.Security.CustomUserPrincipal;
import com.rahim.crm.auth.UserRepository;
import com.rahim.crm.branch.entity.Branch;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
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
import static org.mockito.Mockito.never;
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
        when(userRepository.findAllEnabledByRoleWithBranch(Role.TECHNICIAN)).thenReturn(List.of(techA, techB));
        when(dutyRepository.findAllByTechnicianIdsAndStatus(anyCollection(), eq(DutyStatus.ACTIVE)))
                .thenReturn(List.of(sessionA, sessionB));
        when(locationRepository.findLatestLocationsByDutySessionIds(anyCollection()))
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
        when(userRepository.findAllEnabledByBranchAndRoleWithBranch(1L, Role.TECHNICIAN)).thenReturn(List.of(techA));
        when(dutyRepository.findAllByTechnicianIdsAndStatus(anyCollection(), eq(DutyStatus.ACTIVE)))
                .thenReturn(List.of(sessionA));
        when(locationRepository.findLatestLocationsByDutySessionIds(anyCollection()))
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
        when(locationRepository.findLatestRecordedAt(30L, 100L))
                .thenReturn(Optional.empty());

        TechnicianLocationRequest req = new TechnicianLocationRequest();
        req.setLatitude(23.812);
        req.setLongitude(90.415);
        req.setAccuracy(8.0);

        locationService.updateLocation(req);

        verify(locationRepository).save(any(TechnicianLocation.class));
    }

    @Test
    void updateLocation_withinThrottleWindow_skipsSave() {
        authenticateAs(techA);
        when(dutyRepository.findFirstByTechnician_IdAndStatus(30L, DutyStatus.ACTIVE))
                .thenReturn(Optional.of(sessionA));
        when(locationRepository.findLatestRecordedAt(30L, 100L))
                .thenReturn(Optional.of(LocalDateTime.now().minusSeconds(5)));

        TechnicianLocationRequest req = new TechnicianLocationRequest();
        req.setLatitude(23.812);
        req.setLongitude(90.415);

        locationService.updateLocation(req);

        verify(locationRepository, never()).save(any(TechnicianLocation.class));
    }

    @Test
    void updateLocation_withoutActiveDuty_throwsIllegalState() {
        authenticateAs(techA);
        when(dutyRepository.findFirstByTechnician_IdAndStatus(30L, DutyStatus.ACTIVE))
                .thenReturn(Optional.empty());

        TechnicianLocationRequest req = new TechnicianLocationRequest();
        req.setLatitude(23.812);
        req.setLongitude(90.415);

        assertThrows(IllegalStateException.class, () -> locationService.updateLocation(req));
    }

    @Test
    void updateLocation_asNonTechnician_throwsAccessDenied() {
        authenticateAs(managerA);

        TechnicianLocationRequest req = new TechnicianLocationRequest();
        req.setLatitude(23.812);
        req.setLongitude(90.415);

        assertThrows(AccessDeniedException.class, () -> locationService.updateLocation(req));
    }

    @Test
    void getAllTechnicianLocations_multipleUpdates_returnsOnlyNewestPerTechnician() {
        authenticateAs(managerA);

        when(userRepository.findAllEnabledByBranchAndRoleWithBranch(1L, Role.TECHNICIAN)).thenReturn(List.of(techA));
        when(dutyRepository.findAllByTechnicianIdsAndStatus(anyCollection(), eq(DutyStatus.ACTIVE)))
                .thenReturn(List.of(sessionA));
        when(locationRepository.findLatestLocationsByDutySessionIds(anyCollection()))
                .thenReturn(List.of(locA));

        List<TechnicianLocationResponse> result = locationService.getAllTechnicianLocations();

        assertEquals(1, result.size());
        assertEquals(23.81, result.get(0).getLatitude());
        assertEquals(90.41, result.get(0).getLongitude());
    }

    @Test
    void getLatestLocation_noLocation_returnsEmptyWithoutFakeCoordinates() {
        authenticateAs(managerA);
        when(userRepository.findById(30L)).thenReturn(Optional.of(techA));
        when(dutyRepository.findFirstByTechnician_IdAndStatus(30L, DutyStatus.ACTIVE))
                .thenReturn(Optional.of(sessionA));
        when(locationRepository.findFirstByDutySession_IdOrderByRecordedAtDesc(100L))
                .thenReturn(Optional.empty());

        Optional<TechnicianLocationResponse> result = locationService.getLatestLocation(30L);

        assertTrue(result.isEmpty());
    }

    @Test
    void getLocationHistory_crossBranchManager_throwsAccessDenied() {
        authenticateAs(managerA);
        when(userRepository.findById(31L)).thenReturn(Optional.of(techB));

        assertThrows(
                AccessDeniedException.class,
                () -> locationService.getLocationHistory(31L, 101L, PageRequest.of(0, 20))
        );
    }

    @Test
    void getLocationHistory_dutySessionOwnedByAnotherTechnician_throwsAccessDenied() {
        authenticateAs(admin);
        when(userRepository.findById(30L)).thenReturn(Optional.of(techA));
        when(dutyRepository.findById(101L)).thenReturn(Optional.of(sessionB));

        assertThrows(
                AccessDeniedException.class,
                () -> locationService.getLocationHistory(30L, 101L, PageRequest.of(0, 20))
        );
    }

    @Test
    void getLocationHistory_validRequest_returnsPaginatedHistory() {
        authenticateAs(managerA);
        ReflectionTestUtils.setField(locA, "id", 500L);
        PageRequest pageable = PageRequest.of(0, 20);

        when(userRepository.findById(30L)).thenReturn(Optional.of(techA));
        when(dutyRepository.findById(100L)).thenReturn(Optional.of(sessionA));
        when(locationRepository.findByDutySession_IdOrderByRecordedAtDesc(100L, pageable))
                .thenReturn(new PageImpl<>(List.of(locA)));

        Page<TechnicianLocationHistoryResponse> page =
                locationService.getLocationHistory(30L, 100L, pageable);

        assertEquals(1, page.getTotalElements());
        assertEquals(500L, page.getContent().get(0).getId());
        assertEquals(23.81, page.getContent().get(0).getLatitude());
    }
}
