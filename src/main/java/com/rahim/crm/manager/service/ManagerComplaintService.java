package com.rahim.crm.manager.service;

import com.rahim.crm.auth.UserRepository;
import com.rahim.crm.complaint.dto.ComplaintActionRequest;
import com.rahim.crm.complaint.dto.ComplaintHistoryResponse;
import com.rahim.crm.complaint.dto.ComplaintResponse;
import com.rahim.crm.complaint.entity.Complaint;
import com.rahim.crm.complaint.entity.ComplaintActionType;
import com.rahim.crm.complaint.entity.ComplaintHistory;
import com.rahim.crm.complaint.entity.ComplaintStatus;
import com.rahim.crm.complaint.repository.ComplaintHistoryRepository;
import com.rahim.crm.complaint.repository.ComplaintRepository;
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

@Service
public class ManagerComplaintService {

    private final ComplaintRepository complaintRepository;
    private final ComplaintHistoryRepository historyRepository;
    private final UserRepository userRepository;
    private final TechnicianAssignmentRepository assignmentRepository;
    private final TechnicianDutySessionRepository dutySessionRepository;
    private final TechnicianAssignmentService technicianAssignmentService;

    public ManagerComplaintService(
            ComplaintRepository complaintRepository,
            ComplaintHistoryRepository historyRepository,
            UserRepository userRepository,
            TechnicianAssignmentRepository assignmentRepository,
            TechnicianDutySessionRepository dutySessionRepository,
            TechnicianAssignmentService technicianAssignmentService
    ) {
        this.complaintRepository = complaintRepository;
        this.historyRepository = historyRepository;
        this.userRepository = userRepository;
        this.assignmentRepository = assignmentRepository;
        this.dutySessionRepository = dutySessionRepository;
        this.technicianAssignmentService = technicianAssignmentService;
    }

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

    @Transactional
    public ComplaintResponse reassignTechnician(
            Long managerId,
            Long complaintId,
            Long technicianId
    ) {
        return assignTechnicianInternal(managerId, complaintId, technicianId, true);
    }

    private ComplaintResponse assignTechnicianInternal(
            Long managerId,
            Long complaintId,
            Long technicianId,
            boolean allowReassign
    ) {
        Complaint complaint = getManagerOwnedComplaint(managerId, complaintId);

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
                                    + " cancelled due to manual manager assignment",
                            null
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
                reason,
                null
        );

        return mapToResponse(saved);
    }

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

    private ComplaintResponse mapToResponse(Complaint complaint) {
        return new ComplaintResponse(
                complaint.getId(),
                complaint.getComplaintNumber(),
                complaint.getSubject(),
                complaint.getDescription(),
                complaint.getStatus(),
                complaint.getResolutionNotes(),
                complaint.getBranch() != null ? complaint.getBranch().getId() : null,
                complaint.getBranch() != null ? complaint.getBranch().getName() : null,
                complaint.getAssignedManager() != null ? complaint.getAssignedManager().getId() : null,
                complaint.getAssignedManager() != null ? complaint.getAssignedManager().getName() : null,
                complaint.getAssignedTechnician() != null ? complaint.getAssignedTechnician().getId() : null,
                complaint.getAssignedTechnician() != null ? complaint.getAssignedTechnician().getName() : null,
                complaint.getResolvedAt(),
                complaint.getClosedAt(),
                complaint.getCreatedAt(),
                complaint.getUpdatedAt()
        );
    }

    private ComplaintHistoryResponse mapToHistoryResponse(ComplaintHistory history) {
        return new ComplaintHistoryResponse(
                history.getId(),
                history.getActionType(),
                history.getReason(),
                history.getManagerResponse(),
                history.getPerformedBy().getUsername(),
                history.getCreatedAt()
        );
    }
}
