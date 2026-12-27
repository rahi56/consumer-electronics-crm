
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

    // Find all users assigned to a branch with a specific role.
    List<User> findAllByBranch_IdAndRole(Long branchId, Role role);

    // Find all enabled users with a specific role.
    List<User> findAllByRoleAndEnabledTrue(Role role);

    @Query("""
            SELECT u
            FROM User u
            LEFT JOIN FETCH u.branch
            WHERE u.role = :role
              AND u.enabled = true
            """)
    List<User> findAllEnabledByRoleWithBranch(@Param("role") Role role);

    @Query("""
            SELECT u
            FROM User u
            LEFT JOIN FETCH u.branch
            WHERE u.branch.id = :branchId
              AND u.role = :role
              AND u.enabled = true
            """)
    List<User> findAllEnabledByBranchAndRoleWithBranch(
            @Param("branchId") Long branchId,
            @Param("role") Role role
    );

    // Find the enabled manager assigned to a branch.
    Optional<User> findFirstByBranch_IdAndRoleAndEnabledTrue(
            Long branchId,
            Role role
    );

    // Find enabled managers who are not assigned to any branch.
    List<User> findAllByBranchIsNullAndRoleAndEnabledTrue(Role role);

    // Find all managers who are not assigned to any branch,
    // including both enabled and disabled managers.
    List<User> findAllByBranchIsNullAndRole(Role role);

    // Lock a user row during assignment or update operations.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :userId")
    Optional<User> findByIdForUpdate(
            @Param("userId") Long userId
    );
}
