
package com.rahim.crm.technician.repository;

import com.rahim.crm.technician.entity.TechnicianLocation;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface TechnicianLocationRepository
        extends JpaRepository<TechnicianLocation, Long> {

    /**
     * Latest GPS fix for a technician across all sessions.
     */
    Optional<TechnicianLocation>
    findFirstByTechnician_IdOrderByRecordedAtDesc(Long technicianId);

    /**
     * Latest GPS fix for a specific duty session.
     */
    Optional<TechnicianLocation>
    findFirstByDutySession_IdOrderByRecordedAtDesc(Long dutySessionId);

    /**
     * Paginated GPS history for a duty session, newest first.
     */
    Page<TechnicianLocation>
    findByDutySession_IdOrderByRecordedAtDesc(
            Long dutySessionId,
            Pageable pageable
    );

    /**
     * Latest location for a technician within a specific duty session.
     * Used for location update throttle checks.
     */
    Optional<TechnicianLocation>
    findFirstByTechnician_IdAndDutySession_IdOrderByRecordedAtDesc(
            Long technicianId,
            Long dutySessionId
    );

    /**
     * All GPS locations belonging to the supplied duty sessions.
     */
    @Query("""
            SELECT l
            FROM TechnicianLocation l
            WHERE l.dutySession.id IN :dutySessionIds
            ORDER BY l.recordedAt DESC
            """)
    List<TechnicianLocation> findAllByDutySessionIdsOrderByRecordedAtDesc(
            @Param("dutySessionIds") Collection<Long> dutySessionIds
    );

    /**
     * All GPS locations belonging to technicians of a specific branch.
     * Used by branch managers to view their branch technicians.
     */
    @Query("""
            SELECT l
            FROM TechnicianLocation l
            WHERE l.dutySession.technician.branch.id = :branchId
            ORDER BY l.recordedAt DESC
            """)
    List<TechnicianLocation> findAllByBranchIdOrderByRecordedAtDesc(
            @Param("branchId") Long branchId
    );

    @Query("""
            SELECT MAX(l.recordedAt)
            FROM TechnicianLocation l
            WHERE l.technician.id = :technicianId
              AND l.dutySession.id = :dutySessionId
            """)
    Optional<LocalDateTime> findLatestRecordedAt(
            @Param("technicianId") Long technicianId,
            @Param("dutySessionId") Long dutySessionId
    );

    @Query("""
            SELECT l
            FROM TechnicianLocation l
            WHERE l.id IN (
                SELECT MAX(l2.id)
                FROM TechnicianLocation l2
                WHERE l2.dutySession.id IN :dutySessionIds
                GROUP BY l2.dutySession.id
            )
            """)
    List<TechnicianLocation> findLatestLocationsByDutySessionIds(
            @Param("dutySessionIds") Collection<Long> dutySessionIds
    );
}
