
package com.rahim.crm.repair.repository;

import com.rahim.crm.repair.entity.RepairRecord;
import com.rahim.crm.repair.entity.RepairStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RepairRecordRepository extends JpaRepository<RepairRecord, Long> {

    List<RepairRecord> findAllByComplaint_IdOrderByServiceDateDesc(
            Long complaintId
    );

    List<RepairRecord> findAllByComplaint_Customer_User_IdOrderByServiceDateDesc(
            Long userId
    );

    Optional<RepairRecord> findFirstByComplaint_IdAndStatusOrderByServiceDateDesc(
            Long complaintId,
            RepairStatus status
    );
    Optional<RepairRecord> findByIdAndComplaint_Id(
            Long repairRecordId,
            Long complaintId
    );
}

