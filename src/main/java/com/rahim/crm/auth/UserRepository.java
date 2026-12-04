
package com.rahim.crm.auth;

import com.rahim.crm.entity.Role;
import com.rahim.crm.entity.User;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByRole(Role role);

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByUsernameIgnoreCase(String username);

    List<User> findAllByBranch_IdAndRole(Long branchId, Role role);

    // Find enabled managers assigned to a branch.
    Optional<User> findFirstByBranch_IdAndRoleAndEnabledTrue(
            Long branchId,
            Role role
    );

    // Find enabled managers who are not assigned to any branch.
    List<User> findAllByBranchIsNullAndRoleAndEnabledTrue(Role role);

    // Lock a technician row during assignment processing.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :technicianId")
    Optional<User> findByIdForUpdate(
            @Param("technicianId") Long technicianId
    );
}
