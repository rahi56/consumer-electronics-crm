
package com.rahim.crm.repair.dto;

import com.rahim.crm.repair.entity.RepairPartAction;

import java.time.LocalDateTime;

public class RepairPartUsageResponse {

    private Long id;
    private Long repairRecordId;
    private String repairNumber;

    private String partName;
    private String partSku;
    private String serialNumber;
    private Integer quantity;

    private RepairPartAction action;
    private String reason;

    private String oldPartCondition;
    private String newPartCondition;

    private boolean warrantyCovered;
    private LocalDateTime createdAt;

    public RepairPartUsageResponse(
            Long id,
            Long repairRecordId,
            String repairNumber,
            String partName,
            String partSku,
            String serialNumber,
            Integer quantity,
            RepairPartAction action,
            String reason,
            String oldPartCondition,
            String newPartCondition,
            boolean warrantyCovered,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.repairRecordId = repairRecordId;
        this.repairNumber = repairNumber;
        this.partName = partName;
        this.partSku = partSku;
        this.serialNumber = serialNumber;
        this.quantity = quantity;
        this.action = action;
        this.reason = reason;
        this.oldPartCondition = oldPartCondition;
        this.newPartCondition = newPartCondition;
        this.warrantyCovered = warrantyCovered;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getRepairRecordId() {
        return repairRecordId;
    }

    public String getRepairNumber() {
        return repairNumber;
    }

    public String getPartName() {
        return partName;
    }

    public String getPartSku() {
        return partSku;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public RepairPartAction getAction() {
        return action;
    }

    public String getReason() {
        return reason;
    }

    public String getOldPartCondition() {
        return oldPartCondition;
    }

    public String getNewPartCondition() {
        return newPartCondition;
    }

    public boolean isWarrantyCovered() {
        return warrantyCovered;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
