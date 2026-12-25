
package com.rahim.crm.complaint.service;

import com.rahim.crm.auth.UserRepository;
import com.rahim.crm.branch.entity.Branch;
import com.rahim.crm.branch.repository.BranchRepository;
import com.rahim.crm.complaint.dto.ComplaintActionRequest;
import com.rahim.crm.complaint.dto.ComplaintRequest;
import com.rahim.crm.complaint.dto.ComplaintResponse;
import com.rahim.crm.complaint.dto.ResolveComplaintRequest;
import com.rahim.crm.complaint.entity.Complaint;
import com.rahim.crm.complaint.entity.ComplaintStatus;
import com.rahim.crm.complaint.repository.ComplaintHistoryRepository;
import com.rahim.crm.complaint.repository.ComplaintRepository;
import com.rahim.crm.customer.entity.Customer;
import com.rahim.crm.customer.entity.RegisteredProduct;
import com.rahim.crm.customer.repository.CustomerRepository;
import com.rahim.crm.customer.repository.RegisteredProductRepository;
import com.rahim.crm.entity.Role;
import com.rahim.crm.entity.User;
import com.rahim.crm.repair.repository.RepairRecordRepository;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ComplaintServiceTest {

    @Mock private ComplaintRepository complaintRepository;
    @Mock private ComplaintHistoryRepository historyRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private RegisteredProductRepository registeredProductRepository;
    @Mock private BranchRepository branchRepository;
    @Mock private UserRepository userRepository;
    @Mock private TechnicianAssignmentRepository assignmentRepository;
    @Mock private TechnicianDutySessionRepository dutySessionRepository;
    @Mock private TechnicianAssignmentService technicianAssignmentService;
    @Mock private RepairRecordRepository repairRecordRepository;

    @InjectMocks
    private ComplaintService complaintService;

    private Branch branch;
    private User manager;
    private User technician;
    private Complaint complaint;
    private RegisteredProduct registeredProduct;

    @BeforeEach
    void setUp() {

        branch = new Branch();
        ReflectionTestUtils.setField(branch, "id", 10L);
        branch.setName("Central Branch");
        branch.setLatitude(23.8103);
        branch.setLongitude(90.4125);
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

        User customerUser = new User();
        ReflectionTestUtils.setField(customerUser, "id", 40L);
        customerUser.setName("Customer One");
        customerUser.setRole(Role.CUSTOMER);

        Customer customer = new Customer();
        ReflectionTestUtils.setField(customer, "id", 50L);
        customer.setUser(customerUser);

        complaint = new Complaint();
        ReflectionTestUtils.setField(complaint, "id", 100L);
        complaint.setComplaintNumber("CMP-12345678");
        complaint.setCustomer(customer);
        complaint.setBranch(branch);
        complaint.setAssignedManager(manager);
        complaint.setStatus(ComplaintStatus.OPEN);
        complaint.setSubject("Broken TV");
        complaint.setDescription("No power");
        complaint.setServiceLatitude(23.8110);
        complaint.setServiceLongitude(90.4130);

        registeredProduct = new RegisteredProduct();
        ReflectionTestUtils.setField(registeredProduct, "id", 60L);
        registeredProduct.setCustomer(customer);
        registeredProduct.setSerialNumber("SN-12345");
        registeredProduct.setProductName("Smart TV");
        registeredProduct.setModel("OLED-55");
    }

    private void mockCustomerAndRegisteredProduct() {

        when(customerRepository.findByUser_Id(40L))
                .thenReturn(Optional.of(complaint.getCustomer()));

        when(registeredProductRepository.findById(60L))
                .thenReturn(Optional.of(registeredProduct));
    }

    private ComplaintRequest createComplaintRequest() {

        ComplaintRequest req = new ComplaintRequest();
        req.setRegisteredProductId(60L);
        req.setSubject("Broken TV");
        req.setDescription("No power");
        req.setLatitude(23.8110);
        req.setLongitude(90.4130);

        return req;
    }

    @Test
    void createComplaint_routesToNearestBranchAndTriggersAutoAssignment() {

        ComplaintRequest req = createComplaintRequest();

        mockCustomerAndRegisteredProduct();

        when(branchRepository.findByActiveTrue())
                .thenReturn(List.of(branch));

        when(userRepository.findFirstByBranch_IdAndRoleAndEnabledTrue(
                10L, Role.BRANCH_MANAGER))
                .thenReturn(Optional.of(manager));

        when(complaintRepository.saveAndFlush(any(Complaint.class)))
                .thenAnswer(inv -> {
                    Complaint c = inv.getArgument(0);
                    ReflectionTestUtils.setField(c, "id", 100L);
                    return c;
                });

        ComplaintResponse response = complaintService.createComplaint(40L, req);

        assertNotNull(response);
        assertEquals(10L, response.getBranchId());

        verify(technicianAssignmentService).createAssignmentOffer(100L);
    }

    @Test
    void assignTechnician_success_cancelsPendingOfferAndAssigns() {

        TechnicianAssignment pendingOffer = new TechnicianAssignment();

        User otherTech = new User();
        ReflectionTestUtils.setField(otherTech, "id", 31L);
        otherTech.setName("Other Tech");

        pendingOffer.setTechnician(otherTech);
        pendingOffer.setStatus(AssignmentStatus.PENDING);

        when(complaintRepository.findByIdForUpdate(100L))
                .thenReturn(Optional.of(complaint));

        when(userRepository.findByIdForUpdate(30L))
                .thenReturn(Optional.of(technician));

        when(dutySessionRepository.findActiveSessionForUpdate(30L))
                .thenReturn(Optional.of(new TechnicianDutySession()));

        when(complaintRepository.existsByAssignedTechnician_IdAndStatusNotIn(
                eq(30L), anyList()))
                .thenReturn(false);

        when(assignmentRepository.existsByTechnician_IdAndStatus(
                30L, AssignmentStatus.PENDING))
                .thenReturn(false);

        when(assignmentRepository.findFirstByComplaint_IdAndStatus(
                100L, AssignmentStatus.PENDING))
                .thenReturn(Optional.of(pendingOffer));

        when(complaintRepository.save(any(Complaint.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        ComplaintResponse response =
                complaintService.assignTechnician(20L, 100L, 30L);

        assertEquals(30L, response.getAssignedTechnicianId());
        assertEquals(AssignmentStatus.CANCELLED, pendingOffer.getStatus());

        verify(assignmentRepository).save(pendingOffer);
    }

    @Test
    void assignTechnician_offDuty_throwsBadRequest() {

        when(complaintRepository.findByIdForUpdate(100L))
                .thenReturn(Optional.of(complaint));

        when(userRepository.findByIdForUpdate(30L))
                .thenReturn(Optional.of(technician));

        when(dutySessionRepository.findActiveSessionForUpdate(30L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> complaintService.assignTechnician(20L, 100L, 30L)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void assignTechnician_activeComplaint_throwsConflict() {

        when(complaintRepository.findByIdForUpdate(100L))
                .thenReturn(Optional.of(complaint));

        when(userRepository.findByIdForUpdate(30L))
                .thenReturn(Optional.of(technician));

        when(dutySessionRepository.findActiveSessionForUpdate(30L))
                .thenReturn(Optional.of(new TechnicianDutySession()));

        when(complaintRepository.existsByAssignedTechnician_IdAndStatusNotIn(
                eq(30L), anyList()))
                .thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> complaintService.assignTechnician(20L, 100L, 30L)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void assignTechnician_wrongManager_throwsForbidden() {

        when(complaintRepository.findByIdForUpdate(100L))
                .thenReturn(Optional.of(complaint));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> complaintService.assignTechnician(999L, 100L, 30L)
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void getUnassignedManagerComplaints_returnsPage() {

        PageRequest pageable = PageRequest.of(0, 10);

        when(complaintRepository.findComplaintsRequiringManagerIntervention(
                20L, AssignmentStatus.PENDING, pageable))
                .thenReturn(new PageImpl<>(List.of(complaint)));

        Page<ComplaintResponse> result =
                complaintService.getUnassignedManagerComplaints(20L, pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals("CMP-12345678",
                result.getContent().get(0).getComplaintNumber());
    }

    @Test
    void startAndResolveComplaint_transitionsStatusAndRecordsNotes() {

        complaint.setAssignedTechnician(technician);

        when(complaintRepository.findByIdForUpdate(100L))
                .thenReturn(Optional.of(complaint));

        when(complaintRepository.save(any(Complaint.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        ComplaintResponse started =
                complaintService.startComplaintWork(30L, 100L);

        assertEquals(ComplaintStatus.IN_PROGRESS, started.getStatus());

        ResolveComplaintRequest resolveReq = new ResolveComplaintRequest();
        resolveReq.setResolutionNotes(
                "Replaced faulty power board and tested.");

        ComplaintResponse resolved =
                complaintService.resolveComplaint(30L, 100L, resolveReq);

        assertEquals(ComplaintStatus.RESOLVED, resolved.getStatus());
        assertEquals(
                "Replaced faulty power board and tested.",
                resolved.getResolutionNotes()
        );
        assertNotNull(resolved.getResolvedAt());
    }

    @Test
    void acceptAppeal_reopensClearsTechnicianAndTriggersAutoAssignment() {

        complaint.setStatus(ComplaintStatus.APPEALED);
        complaint.setAssignedTechnician(technician);

        ComplaintActionRequest req = new ComplaintActionRequest();
        req.setReason(
                "Customer provided additional evidence of recurring issue.");

        when(complaintRepository.findByIdForUpdate(100L))
                .thenReturn(Optional.of(complaint));

        when(complaintRepository.saveAndFlush(any(Complaint.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        ComplaintResponse response =
                complaintService.acceptAppeal(20L, 100L, req);

        assertEquals(ComplaintStatus.REOPENED, response.getStatus());
        assertNull(response.getAssignedTechnicianId());

        verify(technicianAssignmentService).createAssignmentOffer(100L);
    }

    @Test
    void rejectAppeal_closesComplaint() {

        complaint.setStatus(ComplaintStatus.APPEALED);

        ComplaintActionRequest req = new ComplaintActionRequest();
        req.setReason("Physical damage is outside warranty terms.");

        when(complaintRepository.findByIdForUpdate(100L))
                .thenReturn(Optional.of(complaint));

        when(complaintRepository.save(any(Complaint.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        ComplaintResponse response =
                complaintService.rejectAppeal(20L, 100L, req);

        assertEquals(ComplaintStatus.CLOSED, response.getStatus());
        assertNotNull(response.getClosedAt());
    }

    @Test
    void closeCustomerComplaint_resolvedToClosed() {

        complaint.setStatus(ComplaintStatus.RESOLVED);

        when(customerRepository.findByUser_Id(40L))
                .thenReturn(Optional.of(complaint.getCustomer()));

        when(complaintRepository.findByIdAndCustomer_User_Id(100L, 40L))
                .thenReturn(Optional.of(complaint));

        when(complaintRepository.save(any(Complaint.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        ComplaintResponse response =
                complaintService.closeCustomerComplaint(40L, 100L);

        assertEquals(ComplaintStatus.CLOSED, response.getStatus());
        assertNotNull(response.getClosedAt());
    }

    @Test
    void createComplaint_ignoresBranchesWithoutValidCoordsOrManagerAndSelectsNearest() {

        Branch invalidCoordsBranch = new Branch();
        ReflectionTestUtils.setField(invalidCoordsBranch, "id", 11L);
        invalidCoordsBranch.setActive(true);
        invalidCoordsBranch.setLatitude(null);
        invalidCoordsBranch.setLongitude(90.41);

        Branch noManagerBranch = new Branch();
        ReflectionTestUtils.setField(noManagerBranch, "id", 12L);
        noManagerBranch.setActive(true);
        noManagerBranch.setLatitude(23.8110);
        noManagerBranch.setLongitude(90.4130);

        Branch fartherValidBranch = new Branch();
        ReflectionTestUtils.setField(fartherValidBranch, "id", 13L);
        fartherValidBranch.setName("Far Branch");
        fartherValidBranch.setActive(true);
        fartherValidBranch.setLatitude(23.9500);
        fartherValidBranch.setLongitude(90.5500);

        User farManager = new User();
        ReflectionTestUtils.setField(farManager, "id", 21L);
        farManager.setRole(Role.BRANCH_MANAGER);
        farManager.setEnabled(true);

        ComplaintRequest req = createComplaintRequest();
        mockCustomerAndRegisteredProduct();

        when(branchRepository.findByActiveTrue())
                .thenReturn(List.of(
                        invalidCoordsBranch,
                        noManagerBranch,
                        fartherValidBranch,
                        branch
                ));

        when(userRepository.findFirstByBranch_IdAndRoleAndEnabledTrue(
                12L, Role.BRANCH_MANAGER))
                .thenReturn(Optional.empty());

        when(userRepository.findFirstByBranch_IdAndRoleAndEnabledTrue(
                13L, Role.BRANCH_MANAGER))
                .thenReturn(Optional.of(farManager));

        when(userRepository.findFirstByBranch_IdAndRoleAndEnabledTrue(
                10L, Role.BRANCH_MANAGER))
                .thenReturn(Optional.of(manager));

        when(complaintRepository.saveAndFlush(any(Complaint.class)))
                .thenAnswer(inv -> {
                    Complaint c = inv.getArgument(0);
                    ReflectionTestUtils.setField(c, "id", 101L);
                    return c;
                });

        ComplaintResponse response =
                complaintService.createComplaint(40L, req);

        assertEquals(10L, response.getBranchId());
        assertEquals(20L, response.getAssignedManagerId());
    }

    @Test
    void createComplaint_noEligibleBranch_throwsConflict() {

        ComplaintRequest req = createComplaintRequest();
        mockCustomerAndRegisteredProduct();

        when(branchRepository.findByActiveTrue())
                .thenReturn(List.of());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> complaintService.createComplaint(40L, req)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }
}
