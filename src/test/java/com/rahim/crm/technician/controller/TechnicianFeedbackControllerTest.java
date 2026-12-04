package com.rahim.crm.technician.controller;

import com.rahim.crm.Security.CustomUserDetailsService;
import com.rahim.crm.Security.CustomUserPrincipal;
import com.rahim.crm.Security.FirstLoginPasswordChangeFilter;
import com.rahim.crm.Security.JwtAuthenticationFilter;
import com.rahim.crm.Security.JwtService;
import com.rahim.crm.config.SecurityConfig;
import com.rahim.crm.entity.Role;
import com.rahim.crm.entity.User;
import com.rahim.crm.technician.dto.TechnicianFeedbackResponse;
import com.rahim.crm.technician.service.TechnicianFeedbackService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TechnicianFeedbackController.class)
@Import(SecurityConfig.class)
@AutoConfigureMockMvc(addFilters = false)
class TechnicianFeedbackControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TechnicianFeedbackService feedbackService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    private FirstLoginPasswordChangeFilter firstLoginPasswordChangeFilter;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private JwtService jwtService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void setAuth(Long id, Role role) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        user.setEmail(role.name().toLowerCase() + "@crm.com");
        user.setPassword("pw");
        user.setRole(role);
        user.setEnabled(true);
        CustomUserPrincipal principal = new CustomUserPrincipal(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );
    }

    @Test
    void submitFeedback_asCustomer_returnsCreated() throws Exception {
        setAuth(40L, Role.CUSTOMER);
        TechnicianFeedbackResponse resp = new TechnicianFeedbackResponse(
                1L, 100L, "CMP-100", 30L, "Tech One", 50L, "Customer One", 5, "Great!", LocalDateTime.now()
        );
        when(feedbackService.submitFeedback(eq(40L), eq(100L), any())).thenReturn(resp);

        mockMvc.perform(post("/api/customer-portal/complaints/100/feedback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"comment\":\"Great!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5))
                .andExpect(jsonPath("$.technicianName").value("Tech One"));
    }

    @Test
    void submitFeedback_invalidRating_returnsBadRequest() throws Exception {
        setAuth(40L, Role.CUSTOMER);
        mockMvc.perform(post("/api/customer-portal/complaints/100/feedback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":6,\"comment\":\"Too high\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getTechnicianFeedback_asManager_returnsOk() throws Exception {
        setAuth(20L, Role.BRANCH_MANAGER);
        when(feedbackService.getTechnicianFeedback(30L)).thenReturn(List.of());

        mockMvc.perform(get("/api/technicians/30/feedback"))
                .andExpect(status().isOk());
    }

    @Test
    void getTechnicianFeedback_asCustomer_returnsForbidden() throws Exception {
        setAuth(40L, Role.CUSTOMER);
        mockMvc.perform(get("/api/technicians/30/feedback"))
                .andExpect(status().isForbidden());
    }
}
