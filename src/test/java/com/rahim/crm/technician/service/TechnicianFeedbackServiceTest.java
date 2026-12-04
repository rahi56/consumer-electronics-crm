package com.rahim.crm.technician.service;

import com.rahim.crm.complaint.entity.Complaint;
import com.rahim.crm.complaint.entity.ComplaintStatus;
import com.rahim.crm.complaint.repository.ComplaintRepository;
import com.rahim.crm.customer.entity.Customer;
import com.rahim.crm.entity.User;
import com.rahim.crm.technician.dto.TechnicianFeedbackRequest;
import com.rahim.crm.technician.dto.TechnicianFeedbackResponse;
import com.rahim.crm.technician.entity.TechnicianFeedback;
import com.rahim.crm.technician.repository.TechnicianFeedbackRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TechnicianFeedbackServiceTest {

    @Mock private TechnicianFeedbackRepository feedbackRepository;
    @Mock private ComplaintRepository complaintRepository;

    @InjectMocks
    private TechnicianFeedbackService feedbackService;

    private Complaint complaint;

    @BeforeEach
    void setUp() {
        Customer customer = new Customer();
        ReflectionTestUtils.setField(customer, "id", 50L);
        customer.setFullName("Customer One");

        User tech = new User();
        ReflectionTestUtils.setField(tech, "id", 30L);
        tech.setName("Tech One");

        complaint = new Complaint();
        ReflectionTestUtils.setField(complaint, "id", 100L);
        complaint.setComplaintNumber("CMP-100");
        complaint.setCustomer(customer);
        complaint.setAssignedTechnician(tech);
        complaint.setStatus(ComplaintStatus.RESOLVED);
    }

    @Test
    void submitFeedback_success() {
        TechnicianFeedbackRequest req = new TechnicianFeedbackRequest();
        req.setRating(5);
        req.setComment("Great service");

        when(complaintRepository.findByIdAndCustomer_User_Id(100L, 40L)).thenReturn(Optional.of(complaint));
        when(feedbackRepository.existsByComplaint_Id(100L)).thenReturn(false);
        when(feedbackRepository.save(any(TechnicianFeedback.class))).thenAnswer(inv -> {
            TechnicianFeedback f = inv.getArgument(0);
            ReflectionTestUtils.setField(f, "id", 1L);
            return f;
        });

        TechnicianFeedbackResponse resp = feedbackService.submitFeedback(40L, 100L, req);

        assertEquals(5, resp.getRating());
        assertEquals("Tech One", resp.getTechnicianName());
    }

    @Test
    void submitFeedback_duplicate_throwsConflict() {
        TechnicianFeedbackRequest req = new TechnicianFeedbackRequest();
        req.setRating(4);

        when(complaintRepository.findByIdAndCustomer_User_Id(100L, 40L)).thenReturn(Optional.of(complaint));
        when(feedbackRepository.existsByComplaint_Id(100L)).thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> feedbackService.submitFeedback(40L, 100L, req)
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }
}
