
package com.rahim.crm.technician.repository;

import com.rahim.crm.technician.entity.Technician;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TechnicianRepository extends JpaRepository<Technician, Long> {

    Optional<Technician> findByUser_Id(Long userId);

    List<Technician> findAllByBranch_Id(Long branchId);

    boolean existsByUser_UsernameIgnoreCase(String username);

    boolean existsByUser_EmailIgnoreCase(String email);

    boolean existsByTechnicianId(String technicianId);
}
