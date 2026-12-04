
package com.rahim.crm.branch.repository;

import com.rahim.crm.branch.entity.Branch;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BranchRepository extends JpaRepository<Branch, Long> {

    Optional<Branch> findByCode(String code);

    boolean existsByCode(String code);

    // Find all active branches
    List<Branch> findByActiveTrue();

    // Lock a branch while assigning or transferring a manager.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Branch b WHERE b.id = :branchId")
    Optional<Branch> findByIdForUpdate(
            @Param("branchId") Long branchId
    );
}
