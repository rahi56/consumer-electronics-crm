
package com.rahim.crm.repair.repository;

import com.rahim.crm.repair.entity.RepairPartUsage;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RepairPartUsageRepository
        extends JpaRepository<RepairPartUsage, Long> {

    List<RepairPartUsage> findAllByRepairRecord_IdOrderByCreatedAtDesc(
            Long repairRecordId
    );

}
