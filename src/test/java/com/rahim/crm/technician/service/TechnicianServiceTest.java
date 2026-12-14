package com.rahim.crm.technician.service;

import com.rahim.crm.Security.CustomUserPrincipal;
import com.rahim.crm.auth.UserRepository;
import com.rahim.crm.branch.entity.Branch;
import com.rahim.crm.branch.repository.BranchRepository;
import com.rahim.crm.entity.Role;
import com.rahim.crm.entity.User;
import com.rahim.crm.technician.dto.TechnicianCreateResponse;
import com.rahim.crm.technician.dto.TechnicianRequest;
import com.rahim.crm.technician.entity.Technician;
import com.rahim.crm.technician.repository.TechnicianRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TechnicianServiceTest {

    @Mock private TechnicianRepository technicianRepository;
    @Mock private BranchRepository branchRepository;
    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks
    private TechnicianService technicianService;

    private Branch branch;
    private User manager;

    @BeforeEach
    void setUp() {
        branch = new Branch();
        ReflectionTestUtils.setField(branch, "id", 10L);
        branch.setName("Central Branch");
        branch.setActive(true);

        manager = new User();
        ReflectionTestUtils.setField(manager, "id", 20L);
        manager.setEmail("manager@crm.com");
        manager.setPassword("pw");
        manager.setRole(Role.BRANCH_MANAGER);
        manager.setBranch(branch);
        manager.setEnabled(true);

        CustomUserPrincipal principal = new CustomUserPrincipal(manager);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createTechnician_asBranchManager_usesManagersBranchAndPopulatesRequiredUserFields() {
        TechnicianRequest req = new TechnicianRequest();
        req.setName("Tech One");
        req.setUsername("techone");
        req.setEmail("TechOne@CRM.com");
        req.setBranchId(999L); // Should be ignored for BRANCH_MANAGER

        when(userRepository.findById(20L)).thenReturn(Optional.of(manager));
        when(userRepository.existsByUsernameIgnoreCase("techone")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("techone@crm.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded-temp");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(technicianRepository.saveAndFlush(any(Technician.class))).thenAnswer(inv -> {
            Technician t = inv.getArgument(0);
            ReflectionTestUtils.setField(t, "id", 7L);
            return t;
        });
        when(technicianRepository.save(any(Technician.class))).thenAnswer(inv -> inv.getArgument(0));

        TechnicianCreateResponse response = technicianService.createTechnician(req);

        assertEquals(10L, response.getBranchId());
        assertEquals("TECH-000007", response.getTechnicianId());
        assertEquals("techone@crm.com", response.getEmail());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertNotNull(savedUser.getPhone());
        assertNotNull(savedUser.getAddress());
        assertNotNull(savedUser.getCity());
        assertNotNull(savedUser.getState());
        assertNotNull(savedUser.getZip());
        assertEquals("TECH-000007", savedUser.getTechnicianId());
    }

    @Test
    void createTechnician_duplicateEmail_throwsConflict() {
        TechnicianRequest req = new TechnicianRequest();
        req.setName("Tech One");
        req.setUsername("techone");
        req.setEmail("dup@crm.com");

        when(userRepository.findById(20L)).thenReturn(Optional.of(manager));
        when(userRepository.existsByUsernameIgnoreCase("techone")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("dup@crm.com")).thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> technicianService.createTechnician(req)
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }
}
