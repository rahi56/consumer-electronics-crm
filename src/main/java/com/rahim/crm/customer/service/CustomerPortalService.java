
package com.rahim.crm.customer.service;

import com.rahim.crm.complaint.dto.RepairRecordResponse;
import com.rahim.crm.repair.repository.RepairRecordRepository;

import com.rahim.crm.customer.dto.CustomerResponse;
import com.rahim.crm.customer.dto.RegisterProductRequest;
import com.rahim.crm.customer.dto.RegisteredProductResponse;
import com.rahim.crm.customer.dto.CustomerUpdateRequest;

import com.rahim.crm.customer.entity.Customer;
import com.rahim.crm.customer.entity.RegisteredProduct;

import com.rahim.crm.customer.repository.CustomerRepository;
import com.rahim.crm.customer.repository.RegisteredProductRepository;

import com.rahim.crm.product.entity.Product;
import com.rahim.crm.product.repository.ProductRepository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CustomerPortalService {

    private final CustomerRepository customerRepository;
    private final RegisteredProductRepository registeredProductRepository;
    private final RepairRecordRepository repairRecordRepository;
    private final ProductRepository productRepository;

    public CustomerPortalService(
            CustomerRepository customerRepository,
            RegisteredProductRepository registeredProductRepository,
            RepairRecordRepository repairRecordRepository,
            ProductRepository productRepository) {

        this.customerRepository = customerRepository;
        this.registeredProductRepository = registeredProductRepository;
        this.repairRecordRepository = repairRecordRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public CustomerResponse getMyProfile(Long userId) {

        Customer customer = customerRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found"
                ));

        return mapToResponse(customer);
    }

    private CustomerResponse mapToResponse(Customer customer) {

        return new CustomerResponse(
                customer.getId(),
                customer.getCustomerCode(),
                customer.getFullName(),
                customer.getPhone(),
                customer.getEmail(),
                customer.getAddress(),
                customer.isActive(),
                customer.getCreatedAt(),
                customer.getUpdatedAt()
        );
    }

    @Transactional
    public CustomerResponse updateMyProfile(
            Long userId,
            CustomerUpdateRequest request) {

        Customer customer = customerRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found"
                ));

        String phone = request.getPhone().trim();

        String email = request.getEmail() == null
                ? null
                : request.getEmail().trim().toLowerCase();

        if (email != null && email.isBlank()) {
            email = null;
        }

        if (customerRepository.existsByPhoneAndIdNot(
                phone, customer.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Phone number already exists"
            );
        }

        if (email != null &&
                customerRepository.existsByEmailIgnoreCaseAndIdNot(
                        email, customer.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists"
            );
        }

        customer.setFullName(request.getFullName().trim());
        customer.setPhone(phone);
        customer.setEmail(email);
        customer.setAddress(request.getAddress());

        Customer updatedCustomer = customerRepository.save(customer);

        return mapToResponse(updatedCustomer);
    }

    @Transactional(readOnly = true)
    public List<RegisteredProductResponse> getMyProducts(Long userId) {

        List<RegisteredProduct> products =
                registeredProductRepository.findByCustomer_User_Id(userId);

        return products.stream()
                .map(this::mapToProductResponse)
                .toList();
    }

    @Transactional
    public RegisteredProductResponse registerProduct(
            Long userId,
            RegisterProductRequest request) {

        Customer customer = customerRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found"
                ));

        // Find product using its catalog barcode.
        String barcode = request.getModelBarcode().trim();

        Product catalogProduct = productRepository
                .findByModelBarcodeIgnoreCase(barcode)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No product found with this barcode"
                ));

        if (!catalogProduct.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This product is currently unavailable for registration"
            );
        }

        // Validate purchase date.
        LocalDate purchaseDate = request.getPurchaseDate();

        if (purchaseDate == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Purchase date is required"
            );
        }

        if (purchaseDate.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Purchase date cannot be in the future"
            );
        }

        // Check serial number uniqueness.
        String serialNumber = request.getSerialNumber().trim();

        if (registeredProductRepository.existsBySerialNumber(serialNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A product with this serial number is already registered"
            );
        }

        // Calculate warranty expiry from catalog warranty duration.
        Integer warrantyDurationMonths =
                catalogProduct.getWarrantyDurationMonths();

        if (warrantyDurationMonths == null || warrantyDurationMonths < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Product warranty duration is not configured correctly"
            );
        }

        LocalDate warrantyExpiryDate =
                purchaseDate.plusMonths(warrantyDurationMonths);

        // Create registered product.
        RegisteredProduct registeredProduct = new RegisteredProduct();

        registeredProduct.setCustomer(customer);
        registeredProduct.setProduct(catalogProduct);

        registeredProduct.setSerialNumber(serialNumber);

        // Preserve product details as historical snapshots.
        registeredProduct.setProductName(catalogProduct.getName());
        registeredProduct.setModel(catalogProduct.getModel());

        registeredProduct.setPurchaseDate(purchaseDate);
        registeredProduct.setWarrantyExpiryDate(warrantyExpiryDate);

        RegisteredProduct savedProduct =
                registeredProductRepository.save(registeredProduct);

        return mapToProductResponse(savedProduct);
    }

    @Transactional(readOnly = true)
    public List<RepairRecordResponse> getMyRepairHistory(Long userId) {

        return repairRecordRepository
                .findAllByComplaint_Customer_User_IdOrderByServiceDateDesc(userId)
                .stream()
                .map(record -> new RepairRecordResponse(
                        record.getId(),
                        record.getRepairNumber(),

                        record.getComplaint().getId(),
                        record.getComplaint().getComplaintNumber(),

                        record.getTechnician().getId(),
                        record.getTechnician().getName(),

                        record.getBranch().getId(),
                        record.getBranch().getName(),

                        record.getDiagnosis(),
                        record.getRepairNotes(),

                        record.getStatus(),
                        record.isWarrantyCovered(),

                        record.getServiceDate(),
                        record.getCompletedAt()
                ))
                .toList();
    }

    private RegisteredProductResponse mapToProductResponse(
            RegisteredProduct registeredProduct) {

        String warrantyStatus;

        if (registeredProduct.getWarrantyExpiryDate() == null) {
            warrantyStatus = "NOT_AVAILABLE";
        } else if (!LocalDate.now().isAfter(
                registeredProduct.getWarrantyExpiryDate())) {

            warrantyStatus = "ACTIVE";
        } else {
            warrantyStatus = "EXPIRED";
        }

        Product catalogProduct = registeredProduct.getProduct();

        return new RegisteredProductResponse(
                registeredProduct.getId(),

                catalogProduct != null
                        ? catalogProduct.getId()
                        : null,

                registeredProduct.getProductName(),

                catalogProduct != null
                        ? catalogProduct.getBrand()
                        : null,

                catalogProduct != null
                        ? catalogProduct.getCategory()
                        : null,

                registeredProduct.getModel(),

                registeredProduct.getSerialNumber(),

                registeredProduct.getPurchaseDate(),

                registeredProduct.getWarrantyExpiryDate(),

                warrantyStatus,

                registeredProduct.getCreatedAt()
        );
    }
}
