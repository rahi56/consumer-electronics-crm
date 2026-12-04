package com.rahim.crm.technician.controller;

import com.rahim.crm.Security.CustomUserDetailsService;
import com.rahim.crm.Security.FirstLoginPasswordChangeFilter;
import com.rahim.crm.Security.JwtAuthenticationFilter;
import com.rahim.crm.Security.JwtService;
import com.rahim.crm.technician.dto.TechnicianLocationHistoryResponse;
import com.rahim.crm.technician.service.TechnicianLocationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Collections;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for {@link TechnicianLocationController#getLocationHistory(Long, Long, int, int)}.
 * Uses {@code @WebMvcTest} to slice the context to the web layer and mocks the service.
 */
@WebMvcTest(TechnicianLocationController.class)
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
}
