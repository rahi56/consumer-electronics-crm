package com.rahim.crm.technician.controller;

import com.rahim.crm.Security.CustomUserDetailsService;
import com.rahim.crm.Security.FirstLoginPasswordChangeFilter;
import com.rahim.crm.Security.JwtAuthenticationFilter;
import com.rahim.crm.Security.JwtService;
import com.rahim.crm.config.SecurityConfig;
import com.rahim.crm.technician.dto.TechnicianLocationHistoryResponse;
import com.rahim.crm.technician.dto.TechnicianLocationResponse;
import com.rahim.crm.technician.service.TechnicianLocationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for {@link TechnicianLocationController}.
 * Uses {@code @WebMvcTest} to slice the context to the web layer and mocks the service.
 */
@WebMvcTest(TechnicianLocationController.class)
@Import(SecurityConfig.class)
@AutoConfigureMockMvc(addFilters = false)
class TechnicianLocationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TechnicianLocationService locationService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    private FirstLoginPasswordChangeFilter firstLoginPasswordChangeFilter;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET location history - returns paginated response for authorized role")
    void getLocationHistory_ReturnsPage() throws Exception {
        // Arrange: mock service to return a single-element page
        TechnicianLocationHistoryResponse sample = new TechnicianLocationHistoryResponse(
                1L, 12.34, 56.78, 5.0, LocalDateTime.now()
        );
        Page<TechnicianLocationHistoryResponse> page = new PageImpl<>(
                Collections.singletonList(sample)
        );

        Mockito.when(locationService.getLocationHistory(
                Mockito.eq(42L), // technicianId
                Mockito.eq(7L),  // dutySessionId
                Mockito.any(Pageable.class)
        )).thenReturn(page);

        // Act & Assert
        mockMvc.perform(get("/api/technicians/location/42/history")
                        .param("dutySessionId", "7")
                        .param("page", "0")
                        .param("size", "10")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].latitude").value(12.34))
                .andExpect(jsonPath("$.content[0].longitude").value(56.78))
                .andExpect(jsonPath("$.content[0].accuracy").value(5.0));
    }

    @Test
    @WithMockUser(roles = "BRANCH_MANAGER")
    void getAllLocations_asManager_returnsOk() throws Exception {
        TechnicianLocationResponse sample = new TechnicianLocationResponse(
                30L, "Tech A", "TECH-000030", 1L, "Branch A", 100L, "ACTIVE",
                23.81, 90.41, 5.0, LocalDateTime.now(), 10L, false
        );
        Mockito.when(locationService.getAllTechnicianLocations()).thenReturn(List.of(sample));

        mockMvc.perform(get("/api/technicians/location/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].technicianName").value("Tech A"))
                .andExpect(jsonPath("$[0].branchName").value("Branch A"))
                .andExpect(jsonPath("$[0].dutyStatus").value("ACTIVE"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllLocations_asAdmin_returnsOk() throws Exception {
        Mockito.when(locationService.getAllTechnicianLocations()).thenReturn(List.of());

        mockMvc.perform(get("/api/technicians/location/all"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "TECHNICIAN")
    void getAllLocations_asTechnician_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/technicians/location/all"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void getAllLocations_asCustomer_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/technicians/location/all"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "TECHNICIAN")
    void updateLocation_asTechnician_returnsOk() throws Exception {
        mockMvc.perform(post("/api/technicians/location/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"latitude\":23.81,\"longitude\":90.41,\"accuracy\":10}"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "BRANCH_MANAGER")
    void updateLocation_asManager_returnsForbidden() throws Exception {
        mockMvc.perform(post("/api/technicians/location/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"latitude\":23.81,\"longitude\":90.41,\"accuracy\":10}"))
                .andExpect(status().isForbidden());
    }
}
