
package com.rahim.crm.repair.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "repair_part_usages",
        indexes = {
                @Index(
                        name = "idx_part_usage_repair",
                        columnList = "repair_record_id"
                ),
                @Index(
                        name = "idx_part_usage_sku",
                        columnList = "part_sku"
                )
        }
)
public class RepairPartUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "repair_record_id", nullable = false)
    private RepairRecord repairRecord;

    @Column(name = "part_name", nullable = false, length = 150)
    private String partName;

    @Column(name = "part_sku", length = 100)
    private String partSku;

    @Column(name = "serial_number", length = 150)
    private String serialNumber;

    @Column(nullable = false)
    private Integer quantity = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RepairPartAction action;

    @Column(nullable = false, length = 1000)
    private String reason;

    @Column(name = "old_part_condition", length = 500)
    private String oldPartCondition;

    @Column(name = "new_part_condition", length = 500)
    private String newPartCondition;

    @Column(nullable = false)
    private boolean warrantyCovered = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public RepairPartUsage() {
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }

        if (quantity == null) {
            quantity = 1;
        }
    }

    public Long getId() {
        return id;
    }

    public RepairRecord getRepairRecord() {
        return repairRecord;
    }

    public void setRepairRecord(RepairRecord repairRecord) {
        this.repairRecord = repairRecord;
    }

    public String getPartName() {
        return partName;
    }

    public void setPartName(String partName) {
        this.partName = partName;
    }

    public String getPartSku() {
        return partSku;
    }

    public void setPartSku(String partSku) {
        this.partSku = partSku;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public RepairPartAction getAction() {
        return action;
    }

    public void setAction(RepairPartAction action) {
        this.action = action;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getOldPartCondition() {
        return oldPartCondition;
    }

    public void setOldPartCondition(String oldPartCondition) {
        this.oldPartCondition = oldPartCondition;
    }

    public String getNewPartCondition() {
        return newPartCondition;
    }

    public void setNewPartCondition(String newPartCondition) {
        this.newPartCondition = newPartCondition;
    }

    public boolean isWarrantyCovered() {
        return warrantyCovered;
    }

    public void setWarrantyCovered(boolean warrantyCovered) {
        this.warrantyCovered = warrantyCovered;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
