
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

    public CustomerPortalService(
            CustomerRepository customerRepository,
            RegisteredProductRepository registeredProductRepository,
            RepairRecordRepository repairRecordRepository) {

        this.customerRepository = customerRepository;
        this.registeredProductRepository = registeredProductRepository;
        this.repairRecordRepository = repairRecordRepository;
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

        String serialNumber = request.getSerialNumber().trim();

        if (registeredProductRepository.existsBySerialNumber(serialNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A product with this serial number is already registered"
            );
        }

        RegisteredProduct product = new RegisteredProduct();
        product.setCustomer(customer);
        product.setSerialNumber(serialNumber);
        product.setProductName(request.getProductName().trim());
        product.setModel(request.getModel().trim());
        product.setPurchaseDate(request.getPurchaseDate());
        product.setWarrantyExpiryDate(request.getWarrantyExpiryDate());

        return mapToProductResponse(
                registeredProductRepository.save(product)
        );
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
            RegisteredProduct product) {

        String warrantyStatus;

        if (product.getWarrantyExpiryDate() == null) {
            warrantyStatus = "NOT_AVAILABLE";
        } else if (!product.getWarrantyExpiryDate().isBefore(LocalDate.now())) {
            warrantyStatus = "ACTIVE";
        } else {
            warrantyStatus = "EXPIRED";
        }

        return new RegisteredProductResponse(
                product.getId(),
                product.getSerialNumber(),
                product.getProductName(),
                product.getModel(),
                product.getPurchaseDate(),
                product.getWarrantyExpiryDate(),
                warrantyStatus,
                product.getCreatedAt()
        );
    }
}
