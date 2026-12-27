package com.rahim.crm.manager.service;

import com.rahim.crm.auth.UserRepository;
import com.rahim.crm.branch.entity.Branch;
import com.rahim.crm.complaint.dto.ComplaintActionRequest;
import com.rahim.crm.complaint.dto.ComplaintResponse;
import com.rahim.crm.complaint.entity.Complaint;
import com.rahim.crm.complaint.entity.ComplaintStatus;
import com.rahim.crm.complaint.repository.ComplaintHistoryRepository;
import com.rahim.crm.complaint.repository.ComplaintRepository;
import com.rahim.crm.customer.entity.Customer;
import com.rahim.crm.entity.Role;
import com.rahim.crm.entity.User;
import com.rahim.crm.technician.entity.TechnicianAssignment;
import com.rahim.crm.technician.entity.TechnicianAssignment.AssignmentStatus;
import com.rahim.crm.technician.entity.TechnicianDutySession;
import com.rahim.crm.technician.repository.TechnicianAssignmentRepository;
import com.rahim.crm.technician.repository.TechnicianDutySessionRepository;
import com.rahim.crm.technician.service.TechnicianAssignmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ManagerComplaintServiceTest {

    @Mock private ComplaintRepository complaintRepository;
    @Mock private ComplaintHistoryRepository historyRepository;
    @Mock private UserRepository userRepository;
    @Mock private TechnicianAssignmentRepository assignmentRepository;
    @Mock private TechnicianDutySessionRepository dutySessionRepository;
    @Mock private TechnicianAssignmentService technicianAssignmentService;

    @InjectMocks
    private ManagerComplaintService managerComplaintService;

    private Branch branch;
    private User manager;
    private User technician;
    private Complaint complaint;

    @BeforeEach
    void setUp() {
        branch = new Branch();
        ReflectionTestUtils.setField(branch, "id", 10L);
        branch.setName("Central Branch");
        branch.setActive(true);

        manager = new User();
        ReflectionTestUtils.setField(manager, "id", 20L);
        manager.setName("Manager One");
        manager.setRole(Role.BRANCH_MANAGER);
        manager.setBranch(branch);
        manager.setEnabled(true);

        technician = new User();
        ReflectionTestUtils.setField(technician, "id", 30L);
        technician.setName("Tech One");
        technician.setRole(Role.TECHNICIAN);
        technician.setBranch(branch);
        technician.setEnabled(true);

        Customer customer = new Customer();
        ReflectionTestUtils.setField(customer, "id", 50L);

        complaint = new Complaint();
        ReflectionTestUtils.setField(complaint, "id", 100L);
        complaint.setComplaintNumber("CMP-12345678");
        complaint.setCustomer(customer);
        complaint.setBranch(branch);
        complaint.setAssignedManager(manager);
        complaint.setStatus(ComplaintStatus.OPEN);
        complaint.setSubject("Broken TV");
        complaint.setDescription("No power");
    }

    @Test
    void assignTechnician_success_cancelsPendingOfferAndAssigns() {
        TechnicianAssignment pendingOffer = new TechnicianAssignment();
        User otherTech = new User();
        ReflectionTestUtils.setField(otherTech, "id", 31L);
        otherTech.setName("Other Tech");
        pendingOffer.setTechnician(otherTech);
        pendingOffer.setStatus(AssignmentStatus.PENDING);

        when(complaintRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(complaint));
        when(userRepository.findByIdForUpdate(30L)).thenReturn(Optional.of(technician));
        when(dutySessionRepository.findActiveSessionForUpdate(30L))
                .thenReturn(Optional.of(new TechnicianDutySession()));
        when(complaintRepository.existsByAssignedTechnician_IdAndStatusNotIn(eq(30L), anyList()))
                .thenReturn(false);
        when(assignmentRepository.existsByTechnician_IdAndStatus(30L, AssignmentStatus.PENDING))
                .thenReturn(false);
        when(assignmentRepository.findFirstByComplaint_IdAndStatus(100L, AssignmentStatus.PENDING))
                .thenReturn(Optional.of(pendingOffer));
        when(complaintRepository.save(any(Complaint.class))).thenAnswer(inv -> inv.getArgument(0));

        ComplaintResponse response = managerComplaintService.assignTechnician(20L, 100L, 30L);

        assertEquals(30L, response.getAssignedTechnicianId());
        assertEquals(AssignmentStatus.CANCELLED, pendingOffer.getStatus());
        verify(assignmentRepository).save(pendingOffer);
    }

    @Test
    void assignTechnician_offDuty_throwsBadRequest() {
        when(complaintRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(complaint));
        when(userRepository.findByIdForUpdate(30L)).thenReturn(Optional.of(technician));
        when(dutySessionRepository.findActiveSessionForUpdate(30L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> managerComplaintService.assignTechnician(20L, 100L, 30L)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void assignTechnician_activeComplaint_throwsConflict() {
        when(complaintRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(complaint));
        when(userRepository.findByIdForUpdate(30L)).thenReturn(Optional.of(technician));
        when(dutySessionRepository.findActiveSessionForUpdate(30L))
                .thenReturn(Optional.of(new TechnicianDutySession()));
        when(complaintRepository.existsByAssignedTechnician_IdAndStatusNotIn(eq(30L), anyList()))
                .thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> managerComplaintService.assignTechnician(20L, 100L, 30L)
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void assignTechnician_wrongManager_throwsForbidden() {
        when(complaintRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(complaint));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> managerComplaintService.assignTechnician(999L, 100L, 30L)
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void getUnassignedManagerComplaints_returnsPage() {
        PageRequest pageable = PageRequest.of(0, 10);
        when(complaintRepository.findComplaintsRequiringManagerIntervention(20L, AssignmentStatus.PENDING, pageable))
                .thenReturn(new PageImpl<>(List.of(complaint)));

        Page<ComplaintResponse> result = managerComplaintService.getUnassignedManagerComplaints(20L, pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals("CMP-12345678", result.getContent().get(0).getComplaintNumber());
    }

    @Test
    void acceptAppeal_reopensClearsTechnicianAndTriggersAutoAssignment() {
        complaint.setStatus(ComplaintStatus.APPEALED);
        complaint.setAssignedTechnician(technician);
        ComplaintActionRequest req = new ComplaintActionRequest();
        req.setReason("Customer provided additional evidence of recurring issue.");

        when(complaintRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(complaint));
        when(complaintRepository.saveAndFlush(any(Complaint.class))).thenAnswer(inv -> inv.getArgument(0));

        ComplaintResponse response = managerComplaintService.acceptAppeal(20L, 100L, req);

        assertEquals(ComplaintStatus.REOPENED, response.getStatus());
        assertNull(response.getAssignedTechnicianId());
        verify(technicianAssignmentService).createAssignmentOffer(100L);
    }

    @Test
    void rejectAppeal_closesComplaint() {
        complaint.setStatus(ComplaintStatus.APPEALED);
        ComplaintActionRequest req = new ComplaintActionRequest();
        req.setReason("Physical damage is outside warranty terms.");

        when(complaintRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(complaint));
        when(complaintRepository.save(any(Complaint.class))).thenAnswer(inv -> inv.getArgument(0));

        ComplaintResponse response = managerComplaintService.rejectAppeal(20L, 100L, req);

        assertEquals(ComplaintStatus.CLOSED, response.getStatus());
        assertNotNull(response.getClosedAt());
    }
}
