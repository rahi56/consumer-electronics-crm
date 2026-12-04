package com.rahim.crm.service;

import com.rahim.crm.branch.repository.BranchRepository;
import com.rahim.crm.complaint.entity.ComplaintStatus;
import com.rahim.crm.complaint.repository.ComplaintRepository;
import com.rahim.crm.customer.repository.CustomerRepository;
import com.rahim.crm.dto.AdminDashboardSummaryResponse;
import com.rahim.crm.technician.entity.TechnicianDutySession.DutyStatus;
import com.rahim.crm.technician.repository.TechnicianDutySessionRepository;
import com.rahim.crm.technician.repository.TechnicianFeedbackRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminReportService {

    private final BranchRepository branchRepository;
    private final CustomerRepository customerRepository;
    private final ComplaintRepository complaintRepository;
    private final TechnicianDutySessionRepository dutySessionRepository;
    private final TechnicianFeedbackRepository feedbackRepository;

    public AdminReportService(
            BranchRepository branchRepository,
            CustomerRepository customerRepository,
            ComplaintRepository complaintRepository,
            TechnicianDutySessionRepository dutySessionRepository,
            TechnicianFeedbackRepository feedbackRepository
    ) {
        this.branchRepository = branchRepository;
        this.customerRepository = customerRepository;
        this.complaintRepository = complaintRepository;
        this.dutySessionRepository = dutySessionRepository;
        this.feedbackRepository = feedbackRepository;
    }

    @Transactional(readOnly = true)
    public AdminDashboardSummaryResponse getDashboardSummary() {
        return new AdminDashboardSummaryResponse(
                branchRepository.count(),
                branchRepository.findByActiveTrue().size(),
                customerRepository.count(),
                dutySessionRepository.countByStatus(DutyStatus.ACTIVE),
                complaintRepository.count(),
                complaintRepository.countByStatus(ComplaintStatus.OPEN),
                complaintRepository.countByStatus(ComplaintStatus.IN_PROGRESS),
                complaintRepository.countByStatus(ComplaintStatus.RESOLVED),
                complaintRepository.countByStatus(ComplaintStatus.CLOSED),
                complaintRepository.countByAssignedTechnicianIsNull(),
                feedbackRepository.findOverallAverageRating()
        );
    }
}
