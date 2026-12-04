package com.rahim.crm.technician.repository;

import com.rahim.crm.technician.entity.TechnicianFeedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TechnicianFeedbackRepository extends JpaRepository<TechnicianFeedback, Long> {

    boolean existsByComplaint_Id(Long complaintId);

    List<TechnicianFeedback> findAllByTechnician_IdOrderByCreatedAtDesc(Long technicianId);

    List<TechnicianFeedback> findAllByCustomer_User_IdOrderByCreatedAtDesc(Long userId);

    @Query("SELECT AVG(f.rating) FROM TechnicianFeedback f WHERE f.technician.id = :technicianId")
    Double findAverageRatingByTechnicianId(@Param("technicianId") Long technicianId);

    @Query("SELECT AVG(f.rating) FROM TechnicianFeedback f")
    Double findOverallAverageRating();
}
