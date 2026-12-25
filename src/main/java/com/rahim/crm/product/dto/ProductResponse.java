
package com.rahim.crm.product.dto;

import java.time.LocalDateTime;

public class ProductResponse {

    private Long id;
    private String name;
    private String brand;
    private String category;
    private String model;
    private String modelBarcode;
    private String description;
    private Integer warrantyDurationMonths;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ProductResponse() {
    }

    public ProductResponse(
            Long id,
            String name,
            String brand,
            String category,
            String model,
            String modelBarcode,
            String description,
            Integer warrantyDurationMonths,
            boolean active,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.id = id;
        this.name = name;
        this.brand = brand;
        this.category = category;
        this.model = model;
        this.modelBarcode = modelBarcode;
        this.description = description;
        this.warrantyDurationMonths = warrantyDurationMonths;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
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

    public String getModelBarcode() {
        return modelBarcode;
    }

    public String getDescription() {
        return description;
    }

    public Integer getWarrantyDurationMonths() {
        return warrantyDurationMonths;
    }

    public boolean isActive() {
        return active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
