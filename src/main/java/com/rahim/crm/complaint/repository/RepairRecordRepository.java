package com.rahim.crm.complaint.repository;

import com.rahim.crm.complaint.entity.RepairRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RepairRecordRepository extends JpaRepository<RepairRecord, Long> {

    List<RepairRecord> findAllByComplaint_IdOrderByServiceDateDesc(Long complaintId);

    List<RepairRecord> findAllByComplaint_Customer_User_IdOrderByServiceDateDesc(Long userId);
}
