
package com.rahim.crm.complaint.service;

import com.rahim.crm.auth.UserRepository;
import com.rahim.crm.branch.entity.Branch;
import com.rahim.crm.branch.repository.BranchRepository;

import com.rahim.crm.complaint.dto.ComplaintActionRequest;
import com.rahim.crm.complaint.dto.ComplaintHistoryResponse;
import com.rahim.crm.complaint.dto.ComplaintRequest;
import com.rahim.crm.complaint.dto.ComplaintResponse;
import com.rahim.crm.complaint.dto.RepairRecordRequest;
import com.rahim.crm.complaint.dto.RepairRecordResponse;
import com.rahim.crm.complaint.dto.ResolveComplaintRequest;

import com.rahim.crm.complaint.entity.Complaint;
import com.rahim.crm.complaint.entity.ComplaintActionType;
import com.rahim.crm.complaint.entity.ComplaintHistory;
import com.rahim.crm.complaint.entity.ComplaintStatus;
import com.rahim.crm.complaint.entity.RepairRecord;

import com.rahim.crm.complaint.repository.ComplaintHistoryRepository;
import com.rahim.crm.complaint.repository.ComplaintRepository;
import com.rahim.crm.complaint.repository.RepairRecordRepository;

import com.rahim.crm.customer.entity.Customer;
import com.rahim.crm.customer.repository.CustomerRepository;

import com.rahim.crm.entity.Role;
import com.rahim.crm.entity.User;
import com.rahim.crm.technician.dto.TechnicianAssignmentResponse;
import com.rahim.crm.technician.entity.TechnicianAssignment;
import com.rahim.crm.technician.entity.TechnicianAssignment.AssignmentStatus;
import com.rahim.crm.technician.repository.TechnicianAssignmentRepository;
import com.rahim.crm.technician.repository.TechnicianDutySessionRepository;
import com.rahim.crm.technician.service.TechnicianAssignmentService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final ComplaintHistoryRepository historyRepository;
    private final CustomerRepository customerRepository;
    private final BranchRepository branchRepository;
    private final UserRepository userRepository;
    private final TechnicianAssignmentRepository assignmentRepository;
    private final TechnicianDutySessionRepository dutySessionRepository;
    private final TechnicianAssignmentService technicianAssignmentService;
    private final RepairRecordRepository repairRecordRepository;

    public ComplaintService(
            ComplaintRepository complaintRepository,
            ComplaintHistoryRepository historyRepository,
            CustomerRepository customerRepository,
            BranchRepository branchRepository,
            UserRepository userRepository,
            TechnicianAssignmentRepository assignmentRepository,
            TechnicianDutySessionRepository dutySessionRepository,
            TechnicianAssignmentService technicianAssignmentService,
            RepairRecordRepository repairRecordRepository
    ) {
        this.complaintRepository = complaintRepository;
        this.historyRepository = historyRepository;
        this.customerRepository = customerRepository;
        this.branchRepository = branchRepository;
        this.userRepository = userRepository;
        this.assignmentRepository = assignmentRepository;
        this.dutySessionRepository = dutySessionRepository;
        this.technicianAssignmentService = technicianAssignmentService;
        this.repairRecordRepository = repairRecordRepository;
    }

    // Create a new complaint and automatically assign branch and manager
    @Transactional
    public ComplaintResponse createComplaint(
            Long userId,
            ComplaintRequest request
    ) {
        Customer customer = getCustomer(userId);

        Complaint complaint = new Complaint();

        complaint.setComplaintNumber(generateComplaintNumber());
        complaint.setCustomer(customer);
        complaint.setSubject(request.getSubject().trim());
        complaint.setDescription(request.getDescription().trim());
        complaint.setStatus(ComplaintStatus.OPEN);

        // Save customer's service location
        complaint.setServiceLatitude(request.getLatitude());
        complaint.setServiceLongitude(request.getLongitude());

        // Find nearest eligible branch and its manager
        assignNearestBranchAndManager(complaint);

        Complaint saved = complaintRepository.saveAndFlush(complaint);

        saveHistory(
                saved,
                customer.getUser(),
                ComplaintActionType.COMPLAINT_CREATED,
                "Complaint submitted by customer"
        );

        // Attempt automatic technician assignment; if none is eligible,
        // the complaint remains unassigned in the branch manager's queue.
        technicianAssignmentService.createAssignmentOffer(saved.getId());

        return mapToResponse(saved);
    }

    // Find nearest active branch with an enabled branch manager
    private void assignNearestBranchAndManager(Complaint complaint) {

        List<Branch> activeBranches = branchRepository.findByActiveTrue();

        Branch nearestBranch = null;
        User nearestManager = null;

        double shortestDistance = Double.MAX_VALUE;

        for (Branch branch : activeBranches) {

            // Find an enabled branch manager
            User manager = userRepository
                    .findFirstByBranch_IdAndRoleAndEnabledTrue(
                            branch.getId(),
                            Role.BRANCH_MANAGER
                    )
                    .orElse(null);

            // Skip branches without an enabled manager
            if (manager == null) {
                continue;
            }

            double distance = calculateDistance(
                    complaint.getServiceLatitude(),
                    complaint.getServiceLongitude(),
                    branch.getLatitude(),
                    branch.getLongitude()
            );

            if (distance < shortestDistance) {

                shortestDistance = distance;
                nearestBranch = branch;
                nearestManager = manager;
            }
        }

        // No eligible branch found
        if (nearestBranch == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No active branch with an enabled branch manager is available"
            );
        }

        // Assign branch and manager
        complaint.setBranch(nearestBranch);
        complaint.setAssignedManager(nearestManager);
    }

    // Calculate distance between two geographic coordinates using Haversine formula
    private double calculateDistance(
            double latitude1,
            double longitude1,
            double latitude2,
            double longitude2
    ) {

        final double EARTH_RADIUS_KM = 6371.0;

        double lat1 = Math.toRadians(latitude1);
        double lat2 = Math.toRadians(latitude2);

        double latitudeDifference =
                Math.toRadians(latitude2 - latitude1);

        double longitudeDifference =
                Math.toRadians(longitude2 - longitude1);

        double a =
                Math.sin(latitudeDifference / 2)
                        * Math.sin(latitudeDifference / 2)
                        +
                        Math.cos(lat1)
                                * Math.cos(lat2)
                                * Math.sin(longitudeDifference / 2)
                                * Math.sin(longitudeDifference / 2);

        double c = 2 * Math.atan2(
                Math.sqrt(a),
                Math.sqrt(1 - a)
        );

        return EARTH_RADIUS_KM * c;
    }

    // View customer's complaints
    @Transactional(readOnly = true)
    public List<ComplaintResponse> getMyComplaints(Long userId) {

        return complaintRepository
                .findByCustomer_User_IdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Reopen a resolved or closed complaint
    @Transactional
    public ComplaintResponse reopenComplaint(
            Long userId,
            Long complaintId,
            ComplaintActionRequest request
    ) {
        Customer customer = getCustomer(userId);

        Complaint complaint = getCustomerComplaint(
                complaintId,
                userId
        );

        if (complaint.getStatus() != ComplaintStatus.RESOLVED
                && complaint.getStatus() != ComplaintStatus.CLOSED) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only resolved or closed complaints can be reopened"
            );
        }

        complaint.setStatus(ComplaintStatus.REOPENED);
        complaint.setAssignedTechnician(null);
        complaint.setResolvedAt(null);
        complaint.setClosedAt(null);

        Complaint saved = complaintRepository.saveAndFlush(complaint);

        saveHistory(
                saved,
                customer.getUser(),
                ComplaintActionType.COMPLAINT_REOPENED,
                request.getReason().trim()
        );

        technicianAssignmentService.createAssignmentOffer(saved.getId());

        return mapToResponse(saved);
    }

    // Customer confirms resolution and closes complaint
    @Transactional
    public ComplaintResponse closeCustomerComplaint(
            Long userId,
            Long complaintId
    ) {
        Customer customer = getCustomer(userId);
        Complaint complaint = getCustomerComplaint(complaintId, userId);

        if (complaint.getStatus() != ComplaintStatus.RESOLVED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only resolved complaints can be closed by the customer"
            );
        }

        complaint.setStatus(ComplaintStatus.CLOSED);
        complaint.setClosedAt(LocalDateTime.now());

        Complaint saved = complaintRepository.save(complaint);

        saveHistory(
                saved,
                customer.getUser(),
                ComplaintActionType.COMPLAINT_CLOSED,
                "Customer confirmed resolution and closed the complaint"
        );

        return mapToResponse(saved);
    }

    // Appeal a resolved or closed complaint
    @Transactional
    public ComplaintResponse appealComplaint(
            Long userId,
            Long complaintId,
            ComplaintActionRequest request
    ) {
        Customer customer = getCustomer(userId);

        Complaint complaint = getCustomerComplaint(
                complaintId,
                userId
        );

        if (complaint.getStatus() != ComplaintStatus.RESOLVED
                && complaint.getStatus() != ComplaintStatus.CLOSED) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only resolved or closed complaints can be appealed"
            );
        }

        complaint.setStatus(ComplaintStatus.APPEALED);

        Complaint saved = complaintRepository.save(complaint);

        saveHistory(
                saved,
                customer.getUser(),
                ComplaintActionType.COMPLAINT_APPEALED,
                request.getReason().trim()
        );

        return mapToResponse(saved);
    }

    // View history of a customer's complaint
    @Transactional(readOnly = true)
    public List<ComplaintHistoryResponse> getComplaintHistory(
            Long userId,
            Long complaintId
    ) {
        getCustomerComplaint(complaintId, userId);

        return historyRepository
                .findByComplaint_IdOrderByCreatedAtAsc(complaintId)
                .stream()
                .map(this::mapToHistoryResponse)
                .toList();
    }

    // Find customer using authenticated user ID
    private Customer getCustomer(Long userId) {

        return customerRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found"
                ));
    }

    // Verify complaint ownership
    private Complaint getCustomerComplaint(
            Long complaintId,
            Long userId
    ) {
        return complaintRepository
                .findByIdAndCustomer_User_Id(complaintId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Complaint not found"
                ));
    }

    // Save an event in complaint history
    private void saveHistory(
            Complaint complaint,
            User performedBy,
            ComplaintActionType actionType,
            String reason
    ) {
        saveHistory(complaint, performedBy, actionType, reason, null);
    }

    private void saveHistory(
            Complaint complaint,
            User performedBy,
            ComplaintActionType actionType,
            String reason,
            String managerResponse
    ) {
        ComplaintHistory history = new ComplaintHistory();

        history.setComplaint(complaint);
        history.setPerformedBy(performedBy);
        history.setActionType(actionType);
        history.setReason(reason);
        history.setManagerResponse(managerResponse);

        historyRepository.save(history);
    }

    // Generate complaint reference number
    private String generateComplaintNumber() {
        return "CMP-" + UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();
    }


    // Map complaint entity to response DTO
    private ComplaintResponse mapToResponse(Complaint complaint) {

        return new ComplaintResponse(
                complaint.getId(),
                complaint.getComplaintNumber(),
                complaint.getSubject(),
                complaint.getDescription(),
                complaint.getStatus(),
                complaint.getResolutionNotes(),

                // Branch
                complaint.getBranch() != null
                        ? complaint.getBranch().getId() : null,
                complaint.getBranch() != null
                        ? complaint.getBranch().getName() : null,

                // Manager
                complaint.getAssignedManager() != null
                        ? complaint.getAssignedManager().getId() : null,
                complaint.getAssignedManager() != null
                        ? complaint.getAssignedManager().getName() : null,

                // Technician
                complaint.getAssignedTechnician() != null
                        ? complaint.getAssignedTechnician().getId() : null,
                complaint.getAssignedTechnician() != null
                        ? complaint.getAssignedTechnician().getName() : null,

                complaint.getResolvedAt(),
                complaint.getClosedAt(),
                complaint.getCreatedAt(),
                complaint.getUpdatedAt()
        );
    }

    // Map history entity to response DTO
    private ComplaintHistoryResponse mapToHistoryResponse(
            ComplaintHistory history
    ) {
        return new ComplaintHistoryResponse(
                history.getId(),
                history.getActionType(),
                history.getReason(),
                history.getManagerResponse(),
                history.getPerformedBy().getUsername(),
                history.getCreatedAt()
        );
    }

    // View complaints assigned to the authenticated branch manager
    @Transactional(readOnly = true)
    public Page<ComplaintResponse> getManagerComplaints(
            Long managerId,
            Pageable pageable
    ) {
        return complaintRepository
                .findByAssignedManager_IdOrderByCreatedAtDesc(managerId, pageable)
                .map(this::mapToResponse);
    }

    // View unassigned complaints for the authenticated branch manager (paginated)
    @Transactional(readOnly = true)
    public Page<ComplaintResponse> getUnassignedManagerComplaints(
            Long managerId,
            Pageable pageable
    ) {
        return complaintRepository
                .findByAssignedManager_IdAndAssignedTechnicianIsNullOrderByCreatedAtDesc(
                        managerId,
                        pageable
                )
                .map(this::mapToResponse);
    }

    // View assignment offers for a complaint owned by the branch manager
    @Transactional(readOnly = true)
    public List<TechnicianAssignmentResponse> getComplaintOffers(
            Long managerId,
            Long complaintId
    ) {
        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Complaint not found"
                ));

        if (complaint.getAssignedManager() == null
                || !complaint.getAssignedManager().getId().equals(managerId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to manage this complaint"
            );
        }

        return assignmentRepository
                .findAllByComplaint_IdOrderByAssignedAtAsc(complaintId)
                .stream()
                .map(technicianAssignmentService::mapToResponse)
                .toList();
    }

    // View complaint history for a complaint owned by the branch manager
    @Transactional(readOnly = true)
    public List<ComplaintHistoryResponse> getManagerComplaintHistory(
            Long managerId,
            Long complaintId
    ) {
        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Complaint not found"
                ));

        if (complaint.getAssignedManager() == null
                || !complaint.getAssignedManager().getId().equals(managerId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to view this complaint"
            );
        }

        return historyRepository
                .findByComplaint_IdOrderByCreatedAtAsc(complaintId)
                .stream()
                .map(this::mapToHistoryResponse)
                .toList();
    }

    // Reassign a technician to a complaint (manager override)
    @Transactional
    public ComplaintResponse reassignTechnician(
            Long managerId,
            Long complaintId,
            Long technicianId
    ) {
        return assignTechnicianInternal(managerId, complaintId, technicianId, true);
    }

    // Assign a technician to a complaint (manual manager assignment)
    @Transactional
    public ComplaintResponse assignTechnician(
            Long managerId,
            Long complaintId,
            Long technicianId
    ) {
        return assignTechnicianInternal(managerId, complaintId, technicianId, false);
    }

    private ComplaintResponse assignTechnicianInternal(
            Long managerId,
            Long complaintId,
            Long technicianId,
            boolean allowReassign
    ) {

        // Lock the complaint to prevent concurrent auto/manual assignment races
        Complaint complaint = complaintRepository.findByIdForUpdate(complaintId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Complaint not found"
                ));

        // Verify that the complaint belongs to this manager
        if (complaint.getAssignedManager() == null
                || !complaint.getAssignedManager().getId().equals(managerId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to manage this complaint"
            );
        }

        if (complaint.getStatus() == ComplaintStatus.RESOLVED
                || complaint.getStatus() == ComplaintStatus.CLOSED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot assign a technician to a resolved or closed complaint"
            );
        }

        if (!allowReassign && complaint.getAssignedTechnician() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Complaint already has an assigned technician"
            );
        }

        // Lock the selected technician before checking availability
        User technician = userRepository.findByIdForUpdate(technicianId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Technician not found"
                ));

        // Verify technician role
        if (technician.getRole() != Role.TECHNICIAN) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected user is not a technician"
            );
        }

        // Verify technician is enabled
        if (!technician.isEnabled()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected technician is not active"
            );
        }

        // Verify technician belongs to the same branch
        if (technician.getBranch() == null
                || complaint.getBranch() == null
                || !technician.getBranch().getId()
                .equals(complaint.getBranch().getId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Technician must belong to the complaint's branch"
            );
        }

        // Verify technician is currently on active duty
        if (dutySessionRepository.findActiveSessionForUpdate(technicianId).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected technician is not currently on duty"
            );
        }

        // Verify technician has no other active complaint
        if (complaintRepository.existsByAssignedTechnician_IdAndStatusNotIn(
                technicianId,
                List.of(ComplaintStatus.RESOLVED, ComplaintStatus.CLOSED)
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Selected technician already has an active complaint"
            );
        }

        // Verify technician has no pending assignment offer
        if (assignmentRepository.existsByTechnician_IdAndStatus(
                technicianId,
                AssignmentStatus.PENDING
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Selected technician currently has a pending assignment offer"
            );
        }

        // Cancel any pending automatic offer on this complaint before manual assignment
        assignmentRepository
                .findFirstByComplaint_IdAndStatus(complaintId, AssignmentStatus.PENDING)
                .ifPresent(pendingOffer -> {
                    pendingOffer.setStatus(AssignmentStatus.CANCELLED);
                    pendingOffer.setRespondedAt(LocalDateTime.now());
                    assignmentRepository.save(pendingOffer);
                    saveHistory(
                            complaint,
                            complaint.getAssignedManager(),
                            ComplaintActionType.TECHNICIAN_ASSIGNED,
                            "Pending offer to technician "
                                    + pendingOffer.getTechnician().getName()
                                    + " cancelled due to manual manager assignment"
                    );
                });

        User previousTech = complaint.getAssignedTechnician();

        // Assign technician
        complaint.setAssignedTechnician(technician);

        Complaint saved = complaintRepository.save(complaint);

        String reason = (allowReassign && previousTech != null)
                ? "Technician reassigned from " + previousTech.getName()
                        + " to " + technician.getName() + " by branch manager"
                : "Technician " + technician.getName() + " assigned by branch manager";

        // Record technician assignment in complaint history
        saveHistory(
                saved,
                complaint.getAssignedManager(),
                ComplaintActionType.TECHNICIAN_ASSIGNED,
                reason
        );

        return mapToResponse(saved);
    }

    // ── Manager workflow: review, appeal, closure ─────────────────────────────

    @Transactional
    public ComplaintResponse reviewComplaint(
            Long managerId,
            Long complaintId,
            ComplaintActionRequest request
    ) {
        Complaint complaint = getManagerOwnedComplaint(managerId, complaintId);

        if (complaint.getStatus() != ComplaintStatus.OPEN
                && complaint.getStatus() != ComplaintStatus.REOPENED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only OPEN or REOPENED complaints can be moved to UNDER_REVIEW"
            );
        }

        complaint.setStatus(ComplaintStatus.UNDER_REVIEW);
        Complaint saved = complaintRepository.save(complaint);

        saveHistory(
                saved,
                complaint.getAssignedManager(),
                ComplaintActionType.MANAGER_RESPONSE,
                "Complaint placed under manager review",
                request.getReason().trim()
        );

        return mapToResponse(saved);
    }

    @Transactional
    public ComplaintResponse acceptAppeal(
            Long managerId,
            Long complaintId,
            ComplaintActionRequest request
    ) {
        Complaint complaint = getManagerOwnedComplaint(managerId, complaintId);

        if (complaint.getStatus() != ComplaintStatus.APPEALED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only APPEALED complaints can have an appeal accepted"
            );
        }

        complaint.setStatus(ComplaintStatus.REOPENED);
        complaint.setAssignedTechnician(null);
        complaint.setResolvedAt(null);
        complaint.setClosedAt(null);

        Complaint saved = complaintRepository.saveAndFlush(complaint);

        saveHistory(
                saved,
                complaint.getAssignedManager(),
                ComplaintActionType.APPEAL_ACCEPTED,
                "Appeal accepted by branch manager",
                request.getReason().trim()
        );

        technicianAssignmentService.createAssignmentOffer(saved.getId());

        return mapToResponse(saved);
    }

    @Transactional
    public ComplaintResponse rejectAppeal(
            Long managerId,
            Long complaintId,
            ComplaintActionRequest request
    ) {
        Complaint complaint = getManagerOwnedComplaint(managerId, complaintId);

        if (complaint.getStatus() != ComplaintStatus.APPEALED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only APPEALED complaints can have an appeal rejected"
            );
        }

        complaint.setStatus(ComplaintStatus.CLOSED);
        complaint.setClosedAt(LocalDateTime.now());

        Complaint saved = complaintRepository.save(complaint);

        saveHistory(
                saved,
                complaint.getAssignedManager(),
                ComplaintActionType.APPEAL_REJECTED,
                "Appeal rejected by branch manager",
                request.getReason().trim()
        );

        return mapToResponse(saved);
    }

    @Transactional
    public ComplaintResponse closeComplaintByManager(
            Long managerId,
            Long complaintId,
            ComplaintActionRequest request
    ) {
        Complaint complaint = getManagerOwnedComplaint(managerId, complaintId);

        if (complaint.getStatus() != ComplaintStatus.RESOLVED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only RESOLVED complaints can be closed"
            );
        }

        complaint.setStatus(ComplaintStatus.CLOSED);
        complaint.setClosedAt(LocalDateTime.now());

        Complaint saved = complaintRepository.save(complaint);

        saveHistory(
                saved,
                complaint.getAssignedManager(),
                ComplaintActionType.COMPLAINT_CLOSED,
                "Complaint closed by branch manager",
                request.getReason().trim()
        );

        return mapToResponse(saved);
    }

    // ── Technician repair workflow ────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<ComplaintResponse> getTechnicianComplaints(
            Long technicianId,
            Pageable pageable
    ) {
        return complaintRepository
                .findByAssignedTechnician_IdOrderByCreatedAtDesc(technicianId, pageable)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public List<ComplaintHistoryResponse> getTechnicianComplaintHistory(
            Long technicianId,
            Long complaintId
    ) {
        getTechnicianOwnedComplaint(technicianId, complaintId);

        return historyRepository
                .findByComplaint_IdOrderByCreatedAtAsc(complaintId)
                .stream()
                .map(this::mapToHistoryResponse)
                .toList();
    }

    @Transactional
    public ComplaintResponse startComplaintWork(
            Long technicianId,
            Long complaintId
    ) {
        Complaint complaint = getTechnicianOwnedComplaint(technicianId, complaintId);

        if (complaint.getStatus() != ComplaintStatus.OPEN
                && complaint.getStatus() != ComplaintStatus.UNDER_REVIEW
                && complaint.getStatus() != ComplaintStatus.REOPENED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Complaint cannot be started from status " + complaint.getStatus()
            );
        }

        complaint.setStatus(ComplaintStatus.IN_PROGRESS);
        Complaint saved = complaintRepository.save(complaint);

        saveHistory(
                saved,
                complaint.getAssignedTechnician(),
                ComplaintActionType.WORK_STARTED,
                "Technician started repair work"
        );

        return mapToResponse(saved);
    }

    @Transactional
    public ComplaintResponse addRepairNotes(
            Long technicianId,
            Long complaintId,
            ComplaintActionRequest request
    ) {
        Complaint complaint = getTechnicianOwnedComplaint(technicianId, complaintId);

        if (complaint.getStatus() != ComplaintStatus.IN_PROGRESS) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Repair notes can only be added while complaint is IN_PROGRESS"
            );
        }

        saveHistory(
                complaint,
                complaint.getAssignedTechnician(),
                ComplaintActionType.REPAIR_NOTES_ADDED,
                request.getReason().trim()
        );

        return mapToResponse(complaint);
    }

    @Transactional
    public ComplaintResponse resolveComplaint(
            Long technicianId,
            Long complaintId,
            ResolveComplaintRequest request
    ) {
        Complaint complaint = getTechnicianOwnedComplaint(technicianId, complaintId);

        if (complaint.getStatus() != ComplaintStatus.IN_PROGRESS) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only IN_PROGRESS complaints can be resolved"
            );
        }

        complaint.setStatus(ComplaintStatus.RESOLVED);
        complaint.setResolutionNotes(request.getResolutionNotes().trim());
        complaint.setResolvedAt(LocalDateTime.now());

        Complaint saved = complaintRepository.save(complaint);

        saveHistory(
                saved,
                complaint.getAssignedTechnician(),
                ComplaintActionType.COMPLAINT_RESOLVED,
                request.getResolutionNotes().trim()
        );

        return mapToResponse(saved);
    }

    @Transactional
    public RepairRecordResponse addRepairRecord(
            Long technicianId,
            Long complaintId,
            RepairRecordRequest request
    ) {
        Complaint complaint = getTechnicianOwnedComplaint(technicianId, complaintId);

        if (complaint.getStatus() != ComplaintStatus.IN_PROGRESS) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Repair records can only be added while complaint is IN_PROGRESS"
            );
        }

        RepairRecord record = new RepairRecord();
        record.setComplaint(complaint);
        record.setTechnician(complaint.getAssignedTechnician());
        record.setDiagnosis(request.getDiagnosis().trim());
        record.setPartsUsed(request.getPartsUsed() != null ? request.getPartsUsed().trim() : null);
        record.setRepairNotes(request.getRepairNotes().trim());
        record.setWarrantyCovered(request.isWarrantyCovered());

        RepairRecord saved = repairRecordRepository.save(record);

        saveHistory(
                complaint,
                complaint.getAssignedTechnician(),
                ComplaintActionType.REPAIR_NOTES_ADDED,
                "Repair record logged: " + saved.getDiagnosis()
        );

        return mapToRepairRecordResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<RepairRecordResponse> getRepairRecords(
            Long technicianId,
            Long complaintId
    ) {
        getTechnicianOwnedComplaint(technicianId, complaintId);

        return repairRecordRepository
                .findAllByComplaint_IdOrderByServiceDateDesc(complaintId)
                .stream()
                .map(this::mapToRepairRecordResponse)
                .toList();
    }

    private RepairRecordResponse mapToRepairRecordResponse(RepairRecord record) {
        return new RepairRecordResponse(
                record.getId(),
                record.getComplaint().getId(),
                record.getComplaint().getComplaintNumber(),
                record.getTechnician().getId(),
                record.getTechnician().getName(),
                record.getDiagnosis(),
                record.getPartsUsed(),
                record.getRepairNotes(),
                record.isWarrantyCovered(),
                record.getServiceDate()
        );
    }

    private Complaint getManagerOwnedComplaint(Long managerId, Long complaintId) {
        Complaint complaint = complaintRepository.findByIdForUpdate(complaintId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Complaint not found"
                ));

        if (complaint.getAssignedManager() == null
                || !complaint.getAssignedManager().getId().equals(managerId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to manage this complaint"
            );
        }

        return complaint;
    }

    private Complaint getTechnicianOwnedComplaint(Long technicianId, Long complaintId) {
        Complaint complaint = complaintRepository.findByIdForUpdate(complaintId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Complaint not found"
                ));

        if (complaint.getAssignedTechnician() == null
                || !complaint.getAssignedTechnician().getId().equals(technicianId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not assigned to this complaint"
            );
        }

        return complaint;
    }


}
