
package com.rahim.crm.technician.repository;

import com.rahim.crm.technician.entity.TechnicianAssignment;
import com.rahim.crm.technician.entity.TechnicianAssignment.AssignmentStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface TechnicianAssignmentRepository
        extends JpaRepository<TechnicianAssignment, Long> {

    Optional<TechnicianAssignment> findFirstByComplaint_IdAndStatus(
            Long complaintId,
            AssignmentStatus status
    );

    List<TechnicianAssignment> findAllByComplaint_IdOrderByAssignedAtAsc(
            Long complaintId
    );

    List<TechnicianAssignment> findAllByTechnician_IdAndStatusOrderByAssignedAtDesc(
            Long technicianId,
            AssignmentStatus status
    );

    List<TechnicianAssignment> findAllByTechnician_IdOrderByAssignedAtDesc(
            Long technicianId
    );

    Optional<TechnicianAssignment> findByIdAndTechnician_Id(
            Long assignmentId,
            Long technicianId
    );

    List<TechnicianAssignment> findAllByComplaint_IdAndStatusIn(
            Long complaintId,
            List<AssignmentStatus> statuses
    );

    boolean existsByComplaint_IdAndStatus(
            Long complaintId,
            AssignmentStatus status
    );

    boolean existsByTechnician_IdAndStatus(
            Long technicianId,
            AssignmentStatus status
    );

    @Query("""
            SELECT DISTINCT a.technician.id
            FROM TechnicianAssignment a
            WHERE a.technician.id IN :technicianIds
              AND a.status = :status
            """)
    Set<Long> findTechnicianIdsByStatus(
            @Param("technicianIds") Collection<Long> technicianIds,
            @Param("status") AssignmentStatus status
    );

    // Find pending assignments whose response deadlines have passed.
    List<TechnicianAssignment>
    findAllByStatusAndResponseDeadlineLessThanEqualOrderByResponseDeadlineAsc(
            AssignmentStatus status,
            LocalDateTime deadline
    );


    //Find technician asignment
    @Query("""
        SELECT
            a.technician.id AS technicianId,
            SUM(
                CASE
                    WHEN a.assignedAt >= :last24Hours THEN 1
                    ELSE 0
                END
            ) AS recentWorkload,
            COUNT(a.id) AS weeklyAssignments
        FROM TechnicianAssignment a
        WHERE a.status = :acceptedStatus
          AND a.assignedAt >= :last7Days
        GROUP BY a.technician.id
        """)
    List<TechnicianAssignmentStats> findTechnicianAssignmentStats(
            @Param("acceptedStatus") AssignmentStatus acceptedStatus,
            @Param("last24Hours") LocalDateTime last24Hours,
            @Param("last7Days") LocalDateTime last7Days
    );











    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM TechnicianAssignment a WHERE a.id = :assignmentId")
    Optional<TechnicianAssignment> findByIdForUpdate(
            @Param("assignmentId") Long assignmentId
    );



}
