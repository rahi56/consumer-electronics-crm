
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

import com.rahim.crm.complaint.repository.ComplaintHistoryRepository;
import com.rahim.crm.complaint.repository.ComplaintRepository;

import com.rahim.crm.customer.entity.Customer;
import com.rahim.crm.customer.entity.RegisteredProduct;
import com.rahim.crm.customer.repository.CustomerRepository;
import com.rahim.crm.customer.repository.RegisteredProductRepository;

import com.rahim.crm.entity.Role;
import com.rahim.crm.entity.User;

import com.rahim.crm.repair.dto.RepairPartUsageRequest;
import com.rahim.crm.repair.dto.RepairPartUsageResponse;
import com.rahim.crm.repair.entity.RepairPartUsage;
import com.rahim.crm.repair.entity.RepairRecord;
import com.rahim.crm.repair.entity.RepairStatus;
import com.rahim.crm.repair.repository.RepairPartUsageRepository;
import com.rahim.crm.repair.repository.RepairRecordRepository;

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
    private final RegisteredProductRepository registeredProductRepository;
    private final BranchRepository branchRepository;
    private final UserRepository userRepository;
    private final TechnicianAssignmentRepository assignmentRepository;
    private final TechnicianDutySessionRepository dutySessionRepository;
    private final TechnicianAssignmentService technicianAssignmentService;
    private final RepairRecordRepository repairRecordRepository;
    private final RepairPartUsageRepository repairPartUsageRepository;

    public ComplaintService(
            ComplaintRepository complaintRepository,
            ComplaintHistoryRepository historyRepository,
            CustomerRepository customerRepository,
            RegisteredProductRepository registeredProductRepository,
            BranchRepository branchRepository,
            UserRepository userRepository,
            TechnicianAssignmentRepository assignmentRepository,
            TechnicianDutySessionRepository dutySessionRepository,
            TechnicianAssignmentService technicianAssignmentService,
            RepairRecordRepository repairRecordRepository,
            RepairPartUsageRepository repairPartUsageRepository
    ) {
        this.complaintRepository = complaintRepository;
        this.historyRepository = historyRepository;
        this.customerRepository = customerRepository;
        this.registeredProductRepository = registeredProductRepository;
        this.branchRepository = branchRepository;
        this.userRepository = userRepository;
        this.assignmentRepository = assignmentRepository;
        this.dutySessionRepository = dutySessionRepository;
        this.technicianAssignmentService = technicianAssignmentService;
        this.repairRecordRepository = repairRecordRepository;
        this.repairPartUsageRepository = repairPartUsageRepository;
    }

    // =========================================================
    // CUSTOMER WORKFLOW
    // =========================================================

    @Transactional
    public ComplaintResponse createComplaint(
            Long userId,
            ComplaintRequest request
    ) {
        Customer customer = getCustomer(userId);

        RegisteredProduct registeredProduct = registeredProductRepository
                .findById(request.getRegisteredProductId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Registered product not found"
                ));

        if (registeredProduct.getCustomer() == null
                || registeredProduct.getCustomer().getUser() == null
                || !registeredProduct.getCustomer().getUser().getId().equals(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to create a complaint for this product"
            );
        }

        Complaint complaint = new Complaint();

        complaint.setComplaintNumber(generateComplaintNumber());
        complaint.setCustomer(customer);
        complaint.setRegisteredProduct(registeredProduct);
        complaint.setSubject(request.getSubject().trim());
        complaint.setDescription(request.getDescription().trim());
        complaint.setStatus(ComplaintStatus.OPEN);

        complaint.setServiceLatitude(request.getLatitude());
        complaint.setServiceLongitude(request.getLongitude());

        assignBranchAndManager(complaint, request.getBranchId());

        Complaint saved = complaintRepository.saveAndFlush(complaint);

        saveHistory(
                saved,
                customer.getUser(),
                ComplaintActionType.COMPLAINT_CREATED,
                "Complaint submitted by customer"
        );

        technicianAssignmentService.createAssignmentOffer(saved.getId());

        return mapToResponse(saved);
    }

    private void assignBranchAndManager(
            Complaint complaint,
            Long requestedBranchId
    ) {

        // Customer selected a specific branch
        if (requestedBranchId != null) {

            Branch selectedBranch = branchRepository.findById(requestedBranchId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Selected branch not found"
                    ));

            if (!selectedBranch.isActive()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Selected branch is inactive"
                );
            }

            User manager = userRepository
                    .findFirstByBranch_IdAndRoleAndEnabledTrue(
                            selectedBranch.getId(),
                            Role.BRANCH_MANAGER
                    )
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Selected branch does not have an enabled branch manager"
                    ));

            complaint.setBranch(selectedBranch);
            complaint.setAssignedManager(manager);

            return;
        }

        // No branch selected: automatically select the nearest eligible branch
        assignNearestBranchAndManager(complaint);
    }

    private void assignNearestBranchAndManager(Complaint complaint) {

        List<Branch> activeBranches = branchRepository.findByActiveTrue();

        Branch nearestBranch = null;
        User nearestManager = null;

        double shortestDistance = Double.MAX_VALUE;

        for (Branch branch : activeBranches) {

            if (!branch.isActive()
                    || !hasValidCoordinates(
                    branch.getLatitude(),
                    branch.getLongitude()
            )) {
                continue;
            }

            User manager = userRepository
                    .findFirstByBranch_IdAndRoleAndEnabledTrue(
                            branch.getId(),
                            Role.BRANCH_MANAGER
                    )
                    .orElse(null);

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

        if (nearestBranch == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No active branch with an enabled branch manager is available"
            );
        }

        complaint.setBranch(nearestBranch);
        complaint.setAssignedManager(nearestManager);
    }

    private boolean hasValidCoordinates(Double latitude, Double longitude) {
        return latitude != null
                && longitude != null
                && latitude >= -90.0
                && latitude <= 90.0
                && longitude >= -180.0
                && longitude <= 180.0;
    }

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

    @Transactional(readOnly = true)
    public List<ComplaintResponse> getMyComplaints(Long userId) {
        return complaintRepository
                .findByCustomer_User_IdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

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

    private Customer getCustomer(Long userId) {
        return customerRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found"
                ));
    }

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

    // =========================================================
    // COMPLAINT HISTORY
    // =========================================================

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

    private String generateComplaintNumber() {
        return "CMP-" + UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();
    }

    private ComplaintResponse mapToResponse(Complaint complaint) {

        return new ComplaintResponse(
                complaint.getId(),
                complaint.getComplaintNumber(),
                complaint.getSubject(),
                complaint.getDescription(),
                complaint.getStatus(),
                complaint.getResolutionNotes(),

                complaint.getBranch() != null
                        ? complaint.getBranch().getId() : null,
                complaint.getBranch() != null
                        ? complaint.getBranch().getName() : null,

                complaint.getAssignedManager() != null
                        ? complaint.getAssignedManager().getId() : null,
                complaint.getAssignedManager() != null
                        ? complaint.getAssignedManager().getName() : null,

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

    // =========================================================
    // BRANCH MANAGER WORKFLOW
    // =========================================================

    @Transactional(readOnly = true)
    public Page<ComplaintResponse> getManagerComplaints(
            Long managerId,
            Pageable pageable
    ) {
        return complaintRepository
                .findByAssignedManager_IdOrderByCreatedAtDesc(managerId, pageable)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public Page<ComplaintResponse> getUnassignedManagerComplaints(
            Long managerId,
            Pageable pageable
    ) {
        return complaintRepository
                .findComplaintsRequiringManagerIntervention(
                        managerId,
                        AssignmentStatus.PENDING,
                        pageable
                )
                .map(this::mapToResponse);
    }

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

    @Transactional
    public ComplaintResponse reassignTechnician(
            Long managerId,
            Long complaintId,
            Long technicianId
    ) {
        return assignTechnicianInternal(managerId, complaintId, technicianId, true);
    }

    @Transactional
    public TechnicianAssignmentResponse autoAssignNearestTechnician(
            Long managerId,
            Long complaintId
    ) {
        getManagerOwnedComplaint(managerId, complaintId);

        TechnicianAssignment assignment = technicianAssignmentService
                .createAssignmentOffer(complaintId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "No eligible on-duty technician with a fresh GPS location is currently available"
                ));

        return technicianAssignmentService.mapToResponse(assignment);
    }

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

        User technician = userRepository.findByIdForUpdate(technicianId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Technician not found"
                ));

        if (technician.getRole() != Role.TECHNICIAN) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected user is not a technician"
            );
        }

        if (!technician.isEnabled()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected technician is not active"
            );
        }

        if (technician.getBranch() == null
                || complaint.getBranch() == null
                || !technician.getBranch().getId()
                .equals(complaint.getBranch().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Technician must belong to the complaint's branch"
            );
        }

        if (dutySessionRepository.findActiveSessionForUpdate(technicianId).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected technician is not currently on duty"
            );
        }

        if (complaintRepository.existsByAssignedTechnician_IdAndStatusNotIn(
                technicianId,
                List.of(ComplaintStatus.RESOLVED, ComplaintStatus.CLOSED)
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Selected technician already has an active complaint"
            );
        }

        if (assignmentRepository.existsByTechnician_IdAndStatus(
                technicianId,
                AssignmentStatus.PENDING
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Selected technician currently has a pending assignment offer"
            );
        }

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

        complaint.setAssignedTechnician(technician);

        Complaint saved = complaintRepository.save(complaint);

        String reason = (allowReassign && previousTech != null)
                ? "Technician reassigned from " + previousTech.getName()
                + " to " + technician.getName() + " by branch manager"
                : "Technician " + technician.getName() + " assigned by branch manager";

        saveHistory(
                saved,
                complaint.getAssignedManager(),
                ComplaintActionType.TECHNICIAN_ASSIGNED,
                reason
        );

        return mapToResponse(saved);
    }

    // =========================================================
    // MANAGER REVIEW, APPEAL AND CLOSURE
    // =========================================================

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

    // =========================================================
    // TECHNICIAN WORKFLOW
    // =========================================================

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
        Complaint complaint = getTechnicianOwnedComplaint(
                technicianId,
                complaintId
        );

        if (complaint.getStatus() != ComplaintStatus.IN_PROGRESS) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only IN_PROGRESS complaints can be resolved"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        complaint.setStatus(ComplaintStatus.RESOLVED);
        complaint.setResolutionNotes(request.getResolutionNotes().trim());
        complaint.setResolvedAt(now);

        Complaint saved = complaintRepository.save(complaint);

        repairRecordRepository
                .findFirstByComplaint_IdAndStatusOrderByServiceDateDesc(
                        complaintId,
                        RepairStatus.IN_PROGRESS
                )
                .ifPresent(record -> {
                    record.setStatus(RepairStatus.COMPLETED);
                    record.setCompletedAt(now);
                    repairRecordRepository.save(record);
                });

        saveHistory(
                saved,
                complaint.getAssignedTechnician(),
                ComplaintActionType.COMPLAINT_RESOLVED,
                request.getResolutionNotes().trim()
        );

        return mapToResponse(saved);
    }

    // =========================================================
    // REPAIR RECORD WORKFLOW
    // =========================================================

    @Transactional
    public RepairRecordResponse addRepairRecord(
            Long technicianId,
            Long complaintId,
            RepairRecordRequest request
    ) {
        Complaint complaint = getTechnicianOwnedComplaint(
                technicianId,
                complaintId
        );

        if (complaint.getStatus() != ComplaintStatus.IN_PROGRESS) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Repair records can only be added while complaint is IN_PROGRESS"
            );
        }

        RepairRecord record = new RepairRecord();

        record.setRepairNumber(
                "REP-" + UUID.randomUUID()
                        .toString()
                        .substring(0, 8)
                        .toUpperCase()
        );

        record.setComplaint(complaint);
        record.setTechnician(complaint.getAssignedTechnician());
        record.setBranch(complaint.getBranch());

        record.setDiagnosis(request.getDiagnosis().trim());
        record.setRepairNotes(request.getRepairNotes().trim());
        record.setWarrantyCovered(request.isWarrantyCovered());

        record.setStatus(RepairStatus.IN_PROGRESS);

        RepairRecord saved = repairRecordRepository.save(record);

        saveHistory(
                complaint,
                complaint.getAssignedTechnician(),
                ComplaintActionType.REPAIR_NOTES_ADDED,
                "Repair record created: " + saved.getRepairNumber()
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

    private RepairRecordResponse mapToRepairRecordResponse(
            RepairRecord record
    ) {
        return new RepairRecordResponse(
                record.getId(),
                record.getRepairNumber(),

                record.getComplaint().getId(),
                record.getComplaint().getComplaintNumber(),

                record.getTechnician().getId(),
                record.getTechnician().getName(),

                record.getBranch().getId(),
                record.getBranch().getName(),

                record.getDiagnosis(),
                record.getRepairNotes(),

                record.getStatus(),
                record.isWarrantyCovered(),

                record.getServiceDate(),
                record.getCompletedAt()
        );
    }

    // =========================================================
    // REPAIR PART USAGE WORKFLOW
    // =========================================================

    @Transactional
    public RepairPartUsageResponse addRepairPartUsage(
            Long technicianId,
            Long complaintId,
            Long repairRecordId,
            RepairPartUsageRequest request
    ) {
        Complaint complaint = getTechnicianOwnedComplaint(
                technicianId,
                complaintId
        );

        if (complaint.getStatus() != ComplaintStatus.IN_PROGRESS) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Parts can only be recorded while complaint is IN_PROGRESS"
            );
        }

        RepairRecord repairRecord = getTechnicianOwnedRepairRecord(
                technicianId,
                complaintId,
                repairRecordId
        );

        if (repairRecord.getStatus() != RepairStatus.IN_PROGRESS) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Parts can only be added to an IN_PROGRESS repair record"
            );
        }

        RepairPartUsage usage = new RepairPartUsage();

        usage.setRepairRecord(repairRecord);
        usage.setPartName(request.getPartName().trim());
        usage.setPartSku(trimToNull(request.getPartSku()));
        usage.setSerialNumber(trimToNull(request.getSerialNumber()));
        usage.setQuantity(request.getQuantity());
        usage.setAction(request.getAction());
        usage.setReason(request.getReason().trim());
        usage.setOldPartCondition(trimToNull(request.getOldPartCondition()));
        usage.setNewPartCondition(trimToNull(request.getNewPartCondition()));
        usage.setWarrantyCovered(request.isWarrantyCovered());

        RepairPartUsage saved = repairPartUsageRepository.save(usage);

        saveHistory(
                complaint,
                complaint.getAssignedTechnician(),
                ComplaintActionType.REPAIR_NOTES_ADDED,
                "Part usage recorded: "
                        + saved.getPartName()
                        + " | Action: "
                        + saved.getAction()
                        + " | Repair: "
                        + repairRecord.getRepairNumber()
        );

        return mapToRepairPartUsageResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<RepairPartUsageResponse> getRepairPartUsages(
            Long technicianId,
            Long complaintId,
            Long repairRecordId
    ) {
        getTechnicianOwnedComplaint(technicianId, complaintId);

        getTechnicianOwnedRepairRecord(
                technicianId,
                complaintId,
                repairRecordId
        );

        return repairPartUsageRepository
                .findAllByRepairRecord_IdOrderByCreatedAtDesc(repairRecordId)
                .stream()
                .map(this::mapToRepairPartUsageResponse)
                .toList();
    }

    private RepairRecord getTechnicianOwnedRepairRecord(
            Long technicianId,
            Long complaintId,
            Long repairRecordId
    ) {
        RepairRecord record = repairRecordRepository
                .findByIdAndComplaint_Id(repairRecordId, complaintId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Repair record not found"
                ));

        if (record.getTechnician() == null
                || !record.getTechnician().getId().equals(technicianId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to access this repair record"
            );
        }

        return record;
    }

    private RepairPartUsageResponse mapToRepairPartUsageResponse(
            RepairPartUsage usage
    ) {
        return new RepairPartUsageResponse(
                usage.getId(),
                usage.getRepairRecord().getId(),
                usage.getRepairRecord().getRepairNumber(),
                usage.getPartName(),
                usage.getPartSku(),
                usage.getSerialNumber(),
                usage.getQuantity(),
                usage.getAction(),
                usage.getReason(),
                usage.getOldPartCondition(),
                usage.getNewPartCondition(),
                usage.isWarrantyCovered(),
                usage.getCreatedAt()
        );
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    // =========================================================
    // OWNERSHIP AND AUTHORIZATION HELPERS
    // =========================================================

    private Complaint getManagerOwnedComplaint(
            Long managerId,
            Long complaintId
    ) {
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

    private Complaint getTechnicianOwnedComplaint(
            Long technicianId,
            Long complaintId
    ) {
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
