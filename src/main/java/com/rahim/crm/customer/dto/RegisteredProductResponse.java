
package com.rahim.crm.customer.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class RegisteredProductResponse {

    private Long id;
    private Long productId;
    private String productName;
    private String brand;
    private String category;
    private String model;
    private String serialNumber;
    private LocalDate purchaseDate;
    private LocalDate warrantyExpiryDate;
    private String warrantyStatus;
    private LocalDateTime createdAt;

    public RegisteredProductResponse() {
    }

    public RegisteredProductResponse(
            Long id,
            Long productId,
            String productName,
            String brand,
            String category,
            String model,
            String serialNumber,
            LocalDate purchaseDate,
            LocalDate warrantyExpiryDate,
            String warrantyStatus,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.productId = productId;
        this.productName = productName;
        this.brand = brand;
        this.category = category;
        this.model = model;
        this.serialNumber = serialNumber;
        this.purchaseDate = purchaseDate;
        this.warrantyExpiryDate = warrantyExpiryDate;
        this.warrantyStatus = warrantyStatus;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public String getBrand() {
        return brand;
    }

    public String getCategory() {
        return category;
    }

    public String getModel() {
        return model;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    public LocalDate getWarrantyExpiryDate() {
        return warrantyExpiryDate;
    }

    public String getWarrantyStatus() {
        return warrantyStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
