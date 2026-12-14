
package com.rahim.crm.repair.dto;

import com.rahim.crm.repair.entity.RepairPartAction;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class RepairPartUsageRequest {

    @NotBlank(message = "Part name is required")
    @Size(max = 150, message = "Part name must not exceed 150 characters")
    private String partName;

    @Size(max = 100, message = "Part SKU must not exceed 100 characters")
    private String partSku;

    @Size(max = 150, message = "Serial number must not exceed 150 characters")
    private String serialNumber;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity = 1;

    @NotNull(message = "Part action is required")
    private RepairPartAction action;

    @NotBlank(message = "Reason is required")
    @Size(max = 1000, message = "Reason must not exceed 1000 characters")
    private String reason;

    @Size(max = 500, message = "Old part condition must not exceed 500 characters")
    private String oldPartCondition;

    @Size(max = 500, message = "New part condition must not exceed 500 characters")
    private String newPartCondition;

    private boolean warrantyCovered = false;

    public RepairPartUsageRequest() {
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
}
