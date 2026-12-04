package com.rahim.crm.technician.service;

import com.rahim.crm.complaint.entity.Complaint;
import com.rahim.crm.complaint.entity.ComplaintStatus;
import com.rahim.crm.complaint.repository.ComplaintRepository;
import com.rahim.crm.technician.dto.TechnicianFeedbackRequest;
import com.rahim.crm.technician.dto.TechnicianFeedbackResponse;
import com.rahim.crm.technician.entity.TechnicianFeedback;
import com.rahim.crm.technician.repository.TechnicianFeedbackRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class TechnicianFeedbackService {

    private final TechnicianFeedbackRepository feedbackRepository;
    private final ComplaintRepository complaintRepository;

    public TechnicianFeedbackService(
            TechnicianFeedbackRepository feedbackRepository,
            ComplaintRepository complaintRepository
    ) {
        this.feedbackRepository = feedbackRepository;
        this.complaintRepository = complaintRepository;
    }

    @Transactional
    public TechnicianFeedbackResponse submitFeedback(
            Long userId,
            Long complaintId,
            TechnicianFeedbackRequest request
    ) {
        Complaint complaint = complaintRepository
                .findByIdAndCustomer_User_Id(complaintId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Complaint not found"
                ));

        if (complaint.getStatus() != ComplaintStatus.RESOLVED
                && complaint.getStatus() != ComplaintStatus.CLOSED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Feedback can only be submitted for resolved or closed complaints"
            );
        }

        if (complaint.getAssignedTechnician() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No technician was assigned to this complaint"
            );
        }

        if (feedbackRepository.existsByComplaint_Id(complaintId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Feedback has already been submitted for this complaint"
            );
        }

        TechnicianFeedback feedback = new TechnicianFeedback();
        feedback.setComplaint(complaint);
        feedback.setCustomer(complaint.getCustomer());
        feedback.setTechnician(complaint.getAssignedTechnician());
        feedback.setRating(request.getRating());
        feedback.setComment(request.getComment() != null ? request.getComment().trim() : null);

        return mapToResponse(feedbackRepository.save(feedback));
    }

    @Transactional(readOnly = true)
    public List<TechnicianFeedbackResponse> getMyFeedback(Long userId) {
        return feedbackRepository
                .findAllByCustomer_User_IdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TechnicianFeedbackResponse> getTechnicianFeedback(Long technicianId) {
        return feedbackRepository
                .findAllByTechnician_IdOrderByCreatedAtDesc(technicianId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private TechnicianFeedbackResponse mapToResponse(TechnicianFeedback feedback) {
        return new TechnicianFeedbackResponse(
                feedback.getId(),
                feedback.getComplaint().getId(),
                feedback.getComplaint().getComplaintNumber(),
                feedback.getTechnician().getId(),
                feedback.getTechnician().getName(),
                feedback.getCustomer().getId(),
                feedback.getCustomer().getFullName(),
                feedback.getRating(),
                feedback.getComment(),
                feedback.getCreatedAt()
        );
    }
}
