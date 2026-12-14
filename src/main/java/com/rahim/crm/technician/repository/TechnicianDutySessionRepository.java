package com.rahim.crm.technician.repository;

import com.rahim.crm.technician.entity.TechnicianDutySession;
import com.rahim.crm.technician.entity.TechnicianDutySession.DutyStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface TechnicianDutySessionRepository
        extends JpaRepository<TechnicianDutySession, Long> {

    Optional<TechnicianDutySession>
    findFirstByTechnician_IdAndStatus(
            Long technicianId,
            DutyStatus status
    );

    boolean existsByTechnician_IdAndStatus(
            Long technicianId,
            DutyStatus status
    );

    @Query("""
            SELECT s
            FROM TechnicianDutySession s
            WHERE s.technician.id IN :technicianIds
              AND s.status = :status
            """)
    List<TechnicianDutySession> findAllByTechnicianIdsAndStatus(
            @Param("technicianIds") Collection<Long> technicianIds,
            @Param("status") DutyStatus status
    );

    long countByStatus(DutyStatus status);

    List<TechnicianDutySession>
    findAllByTechnician_IdOrderByStartedAtDesc(
            Long technicianId
    );

    /**
     * Pessimistic write lock: SELECT ... FOR UPDATE.
     *
     * Called at the start of startDuty() inside a @Transactional method
     * to prevent two simultaneous requests from both passing the
     * "no active session" check and each creating a duplicate session.
     *
     * If a session already exists, it is returned locked so the caller
     * can immediately throw a duplicate-session error. If none exists,
     * Optional.empty() is returned; the write lock on the row is not
     * held (nothing to lock), but the subsequent INSERT is protected
     * by the transaction serialisation at the DB level combined with a
     * unique index defined on the entity.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM TechnicianDutySession s " +
           "WHERE s.technician.id = :technicianId " +
           "AND s.status = 'ACTIVE'")
    Optional<TechnicianDutySession> findActiveSessionForUpdate(
            @Param("technicianId") Long technicianId
    );
}
