
package com.rahim.crm.product.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ProductSaleRequest {

    @NotNull(message = "Product ID is required")
    private Long productId;

    @NotBlank(message = "Serial number is required")
    @Size(max = 100)
    private String serialNumber;

    @NotBlank(message = "Unit barcode is required")
    @Size(max = 100)
    private String unitBarcode;

    @NotNull(message = "Customer ID is required")
    private Long customerId;

    @NotNull(message = "Branch ID is required")
    private Long branchId;

    @NotNull(message = "Sale date is required")
    private LocalDate saleDate;

    @NotNull(message = "Sale price is required")
    @DecimalMin(value = "0.00", message = "Sale price cannot be negative")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal salePrice;

    @Size(max = 100)
    private String invoiceNumber;

    private LocalDate warrantyStartDate;

    @Min(value = 0, message = "Warranty months cannot be negative")
    private Integer warrantyMonths;

    public ProductSaleRequest() {
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public String getUnitBarcode() {
        return unitBarcode;
    }

    public void setUnitBarcode(String unitBarcode) {
        this.unitBarcode = unitBarcode;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public Long getBranchId() {
        return branchId;
    }

    public void setBranchId(Long branchId) {
        this.branchId = branchId;
    }

    public LocalDate getSaleDate() {
        return saleDate;
    }

    public void setSaleDate(LocalDate saleDate) {
        this.saleDate = saleDate;
    }

    public BigDecimal getSalePrice() {
        return salePrice;
    }

    public void setSalePrice(BigDecimal salePrice) {
        this.salePrice = salePrice;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
    }

    public LocalDate getWarrantyStartDate() {
        return warrantyStartDate;
    }

    public void setWarrantyStartDate(LocalDate warrantyStartDate) {
        this.warrantyStartDate = warrantyStartDate;
    }

    public Integer getWarrantyMonths() {
        return warrantyMonths;
    }

    public void setWarrantyMonths(Integer warrantyMonths) {
        this.warrantyMonths = warrantyMonths;
    }
}
