package com.rahim.crm.service;

import com.rahim.crm.branch.entity.Branch;
import com.rahim.crm.branch.repository.BranchRepository;
import com.rahim.crm.complaint.entity.ComplaintStatus;
import com.rahim.crm.complaint.repository.ComplaintRepository;
import com.rahim.crm.customer.repository.CustomerRepository;
import com.rahim.crm.dto.AdminDashboardSummaryResponse;
import com.rahim.crm.technician.entity.TechnicianDutySession.DutyStatus;
import com.rahim.crm.technician.repository.TechnicianDutySessionRepository;
import com.rahim.crm.technician.repository.TechnicianFeedbackRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminReportServiceTest {

    @Mock private BranchRepository branchRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private ComplaintRepository complaintRepository;
    @Mock private TechnicianDutySessionRepository dutySessionRepository;
    @Mock private TechnicianFeedbackRepository feedbackRepository;

    @InjectMocks
    private AdminReportService adminReportService;

    @Test
    void getDashboardSummary_aggregatesAllMetrics() {
        when(branchRepository.count()).thenReturn(5L);
        when(branchRepository.findByActiveTrue()).thenReturn(List.of(new Branch(), new Branch(), new Branch()));
        when(customerRepository.count()).thenReturn(120L);
        when(dutySessionRepository.countByStatus(DutyStatus.ACTIVE)).thenReturn(8L);
        when(complaintRepository.count()).thenReturn(45L);
        when(complaintRepository.countByStatus(ComplaintStatus.OPEN)).thenReturn(10L);
        when(complaintRepository.countByStatus(ComplaintStatus.IN_PROGRESS)).thenReturn(12L);
        when(complaintRepository.countByStatus(ComplaintStatus.RESOLVED)).thenReturn(8L);
        when(complaintRepository.countByStatus(ComplaintStatus.CLOSED)).thenReturn(15L);
        when(complaintRepository.countByAssignedTechnicianIsNull()).thenReturn(4L);
        when(feedbackRepository.findOverallAverageRating()).thenReturn(4.65);

        AdminDashboardSummaryResponse summary = adminReportService.getDashboardSummary();

        assertEquals(5L, summary.getTotalBranches());
        assertEquals(3L, summary.getActiveBranches());
        assertEquals(120L, summary.getTotalCustomers());
        assertEquals(8L, summary.getActiveDutyTechnicians());
        assertEquals(45L, summary.getTotalComplaints());
        assertEquals(10L, summary.getOpenComplaints());
        assertEquals(12L, summary.getInProgressComplaints());
        assertEquals(8L, summary.getResolvedComplaints());
        assertEquals(15L, summary.getClosedComplaints());
        assertEquals(4L, summary.getUnassignedComplaints());
        assertEquals(4.65, summary.getAverageTechnicianRating());
    }
}
