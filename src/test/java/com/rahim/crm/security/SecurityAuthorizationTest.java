package com.rahim.crm.security;

import com.rahim.crm.Security.CustomUserDetailsService;
import com.rahim.crm.Security.FirstLoginPasswordChangeFilter;
import com.rahim.crm.Security.JwtAuthenticationFilter;
import com.rahim.crm.Security.JwtService;
import com.rahim.crm.complaint.service.ComplaintService;
import com.rahim.crm.config.SecurityConfig;
import com.rahim.crm.controller.AdminReportController;
import com.rahim.crm.customer.controller.CustomerPortalController;
import com.rahim.crm.customer.service.CustomerPortalService;
import com.rahim.crm.dto.AdminDashboardSummaryResponse;
import com.rahim.crm.manager.controller.ManagerComplaintController;
import com.rahim.crm.manager.service.ManagerComplaintService;
import com.rahim.crm.service.AdminReportService;
import com.rahim.crm.technician.controller.TechnicianComplaintController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        AdminReportController.class,
        ManagerComplaintController.class,
        TechnicianComplaintController.class,
        CustomerPortalController.class
})
@Import(SecurityConfig.class)
@AutoConfigureMockMvc(addFilters = false)
class SecurityAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean private AdminReportService adminReportService;
    @MockitoBean private ComplaintService complaintService;
    @MockitoBean private ManagerComplaintService managerComplaintService;
    @MockitoBean private CustomerPortalService customerPortalService;
    @MockitoBean private JwtAuthenticationFilter jwtAuthenticationFilter;
    @MockitoBean private FirstLoginPasswordChangeFilter firstLoginPasswordChangeFilter;
    @MockitoBean private CustomUserDetailsService customUserDetailsService;
    @MockitoBean private JwtService jwtService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminReport_asAdmin_returnsOk() throws Exception {
        when(adminReportService.getDashboardSummary()).thenReturn(new AdminDashboardSummaryResponse());
        mockMvc.perform(get("/api/admin/reports/summary"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "BRANCH_MANAGER")
    void adminReport_asManager_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/admin/reports/summary"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "TECHNICIAN")
    void managerUnassigned_asTechnician_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/manager/complaints/unassigned"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void technicianAssigned_asCustomer_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/technicians/complaints/assigned"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "BRANCH_MANAGER")
    void customerProducts_asManager_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/customer-portal/products"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void managerComplaints_asAdmin_returnsForbidden() throws Exception {
        when(managerComplaintService.getManagerComplaints(any(), any())).thenReturn(Page.empty());
        mockMvc.perform(get("/api/manager/complaints"))
                .andExpect(status().isForbidden());
    }
}
