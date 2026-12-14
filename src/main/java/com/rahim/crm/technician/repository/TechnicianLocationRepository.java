package com.rahim.crm.technician.repository;

import com.rahim.crm.technician.entity.TechnicianLocation;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface TechnicianLocationRepository
        extends JpaRepository<TechnicianLocation, Long> {

    /** Latest GPS fix for a technician across all sessions (for quick lookup). */
    Optional<TechnicianLocation>
    findFirstByTechnician_IdOrderByRecordedAtDesc(Long technicianId);

    /** All GPS fixes for a duty session, newest first (unbounded — internal use). */
    Optional<TechnicianLocation>
    findFirstByDutySession_IdOrderByRecordedAtDesc(Long dutySessionId);

    /**
     * Paginated GPS history for a duty session, newest first.
     * Used by the manager/admin location history endpoint.
     */
    Page<TechnicianLocation>
    findByDutySession_IdOrderByRecordedAtDesc(Long dutySessionId, Pageable pageable);

    /**
     * Find the most recent location for a technician within a specific duty session.
     * Used for throttle checks (compare recordedAt of last saved fix).
     */
    Optional<TechnicianLocation>
    findFirstByTechnician_IdAndDutySession_IdOrderByRecordedAtDesc(
            Long technicianId,
            Long dutySessionId
    );

    @Query("""
            SELECT l
            FROM TechnicianLocation l
            WHERE l.dutySession.id IN :dutySessionIds
            ORDER BY l.recordedAt DESC
            """)
    List<TechnicianLocation> findAllByDutySessionIdsOrderByRecordedAtDesc(
            @Param("dutySessionIds") Collection<Long> dutySessionIds
    );
}
