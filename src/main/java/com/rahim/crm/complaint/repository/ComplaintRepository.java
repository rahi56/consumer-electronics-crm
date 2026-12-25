
package com.rahim.crm.complaint.repository;

import com.rahim.crm.complaint.entity.Complaint;
import com.rahim.crm.complaint.entity.ComplaintStatus;
import com.rahim.crm.technician.entity.TechnicianAssignment.AssignmentStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface ComplaintRepository
        extends JpaRepository<Complaint, Long> {

    Optional<Complaint> findByComplaintNumber(String complaintNumber);

    boolean existsByComplaintNumber(String complaintNumber);

    List<Complaint> findByCustomer_User_IdOrderByCreatedAtDesc(Long userId);

    Optional<Complaint> findByIdAndCustomer_User_Id(
            Long complaintId,
            Long userId
    );

    List<Complaint> findByStatus(ComplaintStatus status);

    // Find complaints assigned to a particular branch manager.
    List<Complaint> findByAssignedManager_IdOrderByCreatedAtDesc(
            Long managerId
    );

    // Paginated complaints assigned to a particular branch manager.
    Page<Complaint> findByAssignedManager_IdOrderByCreatedAtDesc(
            Long managerId,
            Pageable pageable
    );

    // Paginated complaints assigned to a particular technician.
    Page<Complaint> findByAssignedTechnician_IdOrderByCreatedAtDesc(
            Long technicianId,
            Pageable pageable
    );

    // Find complaints assigned to a manager but without a technician.
    List<Complaint> findByAssignedManager_IdAndAssignedTechnicianIsNullOrderByCreatedAtDesc(
            Long managerId
    );

    // Paginated unassigned complaints for a branch manager.
    Page<Complaint> findByAssignedManager_IdAndAssignedTechnicianIsNullOrderByCreatedAtDesc(
            Long managerId,
            Pageable pageable
    );

    // Find complaints requiring manager intervention.
    // Exclude complaints that already have a pending technician offer.
    @Query(
            value = """
                    SELECT c
                    FROM Complaint c
                    WHERE c.assignedManager.id = :managerId
                      AND c.assignedTechnician IS NULL
                      AND NOT EXISTS (
                          SELECT a.id
                          FROM TechnicianAssignment a
                          WHERE a.complaint = c
                            AND a.status = :pendingStatus
                      )
                    ORDER BY c.createdAt DESC
                    """,
            countQuery = """
                    SELECT COUNT(c)
                    FROM Complaint c
                    WHERE c.assignedManager.id = :managerId
                      AND c.assignedTechnician IS NULL
                      AND NOT EXISTS (
                          SELECT a.id
                          FROM TechnicianAssignment a
                          WHERE a.complaint = c
                            AND a.status = :pendingStatus
                      )
                    """
    )
    Page<Complaint> findComplaintsRequiringManagerIntervention(
            @Param("managerId") Long managerId,
            @Param("pendingStatus") AssignmentStatus pendingStatus,
            Pageable pageable
    );

    // Lock a complaint while processing its assignment.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Complaint c WHERE c.id = :complaintId")
    Optional<Complaint> findByIdForUpdate(
            @Param("complaintId") Long complaintId
    );

    // Check whether a technician has another active complaint.
    boolean existsByAssignedTechnician_IdAndStatusNotIn(
            Long technicianId,
            List<ComplaintStatus> excludedStatuses
    );

    @Query("""
            SELECT DISTINCT c.assignedTechnician.id
            FROM Complaint c
            WHERE c.assignedTechnician.id IN :technicianIds
              AND c.status NOT IN :excludedStatuses
            """)
    Set<Long> findTechnicianIdsWithActiveComplaints(
            @Param("technicianIds") Collection<Long> technicianIds,
            @Param("excludedStatuses") List<ComplaintStatus> excludedStatuses
    );

    long countByStatus(ComplaintStatus status);

    long countByAssignedTechnicianIsNull();
}
