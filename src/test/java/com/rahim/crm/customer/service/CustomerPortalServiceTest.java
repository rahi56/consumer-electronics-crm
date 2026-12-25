
package com.rahim.crm.customer.service;

import com.rahim.crm.branch.entity.Branch;
import com.rahim.crm.complaint.dto.RepairRecordResponse;
import com.rahim.crm.complaint.entity.Complaint;
import com.rahim.crm.customer.dto.CustomerResponse;
import com.rahim.crm.customer.dto.CustomerUpdateRequest;
import com.rahim.crm.customer.dto.RegisterProductRequest;
import com.rahim.crm.customer.dto.RegisteredProductResponse;
import com.rahim.crm.customer.entity.Customer;
import com.rahim.crm.customer.entity.RegisteredProduct;
import com.rahim.crm.customer.repository.CustomerRepository;
import com.rahim.crm.customer.repository.RegisteredProductRepository;
import com.rahim.crm.entity.User;
import com.rahim.crm.product.entity.Product;
import com.rahim.crm.product.repository.ProductRepository;
import com.rahim.crm.repair.entity.RepairRecord;
import com.rahim.crm.repair.repository.RepairRecordRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerPortalServiceTest {

    private static final String BARCODE = "8901234567890";

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private RegisteredProductRepository registeredProductRepository;

    @Mock
    private RepairRecordRepository repairRecordRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private CustomerPortalService customerPortalService;

    private Customer customer;

    @BeforeEach
    void setUp() {

        customer = new Customer();

        ReflectionTestUtils.setField(customer, "id", 50L);

        customer.setCustomerCode("CUS-0001");
        customer.setFullName("Customer One");
        customer.setPhone("01700000000");
        customer.setEmail("cust@crm.com");
        customer.setAddress("Dhaka");
        customer.setActive(true);
    }

    private Product createProduct() {

        Product product = new Product();

        ReflectionTestUtils.setField(product, "id", 1L);

        product.setName("Smart TV");
        product.setBrand("Samsung");
        product.setCategory("TELEVISION");
        product.setModel("OLED-55");
        product.setModelBarcode(BARCODE);
        product.setDescription("Samsung Smart TV");
        product.setWarrantyDurationMonths(12);
        product.setActive(true);

        return product;
    }

    @Test
    void registerProduct_success() {

        RegisterProductRequest req = new RegisterProductRequest();

        LocalDate purchaseDate = LocalDate.now().minusMonths(2);
        LocalDate expectedExpiryDate = purchaseDate.plusMonths(12);

        req.setModelBarcode(BARCODE);
        req.setSerialNumber("SN-12345");
        req.setPurchaseDate(purchaseDate);

        when(customerRepository.findByUser_Id(40L))
                .thenReturn(Optional.of(customer));

        when(productRepository.findByModelBarcodeIgnoreCase(BARCODE))
                .thenReturn(Optional.of(createProduct()));

        when(registeredProductRepository.existsBySerialNumber("SN-12345"))
                .thenReturn(false);

        when(registeredProductRepository.save(any(RegisteredProduct.class)))
                .thenAnswer(inv -> {
                    RegisteredProduct p = inv.getArgument(0);

                    ReflectionTestUtils.setField(p, "id", 1L);

                    return p;
                });

        RegisteredProductResponse resp =
                customerPortalService.registerProduct(40L, req);

        assertEquals("SN-12345", resp.getSerialNumber());
        assertEquals("ACTIVE", resp.getWarrantyStatus());
        assertEquals(1L, resp.getProductId());
        assertEquals("Samsung", resp.getBrand());
        assertEquals("Smart TV", resp.getProductName());

        // Verify automatically calculated warranty expiry.
        assertEquals(expectedExpiryDate, resp.getWarrantyExpiryDate());
    }

    @Test
    void registerProduct_duplicateSerial_throwsConflict() {

        RegisterProductRequest req = new RegisterProductRequest();

        req.setModelBarcode(BARCODE);
        req.setSerialNumber("SN-12345");
        req.setPurchaseDate(LocalDate.now().minusMonths(2));

        when(customerRepository.findByUser_Id(40L))
                .thenReturn(Optional.of(customer));

        when(productRepository.findByModelBarcodeIgnoreCase(BARCODE))
                .thenReturn(Optional.of(createProduct()));

        when(registeredProductRepository.existsBySerialNumber("SN-12345"))
                .thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> customerPortalService.registerProduct(40L, req)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void getMyProducts_computesWarrantyStatuses() {

        RegisteredProduct active = new RegisteredProduct();

        ReflectionTestUtils.setField(active, "id", 1L);

        active.setSerialNumber("SN-1");
        active.setProductName("TV");
        active.setModel("M1");
        active.setWarrantyExpiryDate(LocalDate.now().plusDays(10));

        RegisteredProduct expired = new RegisteredProduct();

        ReflectionTestUtils.setField(expired, "id", 2L);

        expired.setSerialNumber("SN-2");
        expired.setProductName("AC");
        expired.setModel("M2");
        expired.setWarrantyExpiryDate(LocalDate.now().minusDays(1));

        when(registeredProductRepository.findByCustomer_User_Id(40L))
                .thenReturn(List.of(active, expired));

        List<RegisteredProductResponse> result =
                customerPortalService.getMyProducts(40L);

        assertEquals(2, result.size());
        assertEquals("ACTIVE", result.get(0).getWarrantyStatus());
        assertEquals("EXPIRED", result.get(1).getWarrantyStatus());
    }

    @Test
    void updateMyProfile_duplicatePhone_throwsConflict() {

        CustomerUpdateRequest req = new CustomerUpdateRequest();

        req.setFullName("Updated Name");
        req.setPhone("01811111111");
        req.setEmail("new@crm.com");
        req.setAddress("New Address");

        when(customerRepository.findByUser_Id(40L))
                .thenReturn(Optional.of(customer));

        when(customerRepository.existsByPhoneAndIdNot(
                "01811111111",
                50L
        )).thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> customerPortalService.updateMyProfile(40L, req)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void getMyRepairHistory_mapsRecords() {

        Complaint complaint = new Complaint();

        ReflectionTestUtils.setField(complaint, "id", 100L);
        complaint.setComplaintNumber("CMP-100");

        User tech = new User();

        ReflectionTestUtils.setField(tech, "id", 30L);
        tech.setName("Tech One");

        Branch branch = new Branch();

        ReflectionTestUtils.setField(branch, "id", 10L);
        branch.setName("Central Branch");

        RepairRecord record = new RepairRecord();

        ReflectionTestUtils.setField(record, "id", 7L);

        record.setComplaint(complaint);
        record.setBranch(branch);
        record.setTechnician(tech);
        record.setDiagnosis("Blown fuse");
        record.setRepairNotes("Replaced fuse and verified");
        record.setWarrantyCovered(true);

        ReflectionTestUtils.setField(
                record,
                "serviceDate",
                LocalDateTime.now()
        );

        when(repairRecordRepository
                .findAllByComplaint_Customer_User_IdOrderByServiceDateDesc(40L))
                .thenReturn(List.of(record));

        List<RepairRecordResponse> history =
                customerPortalService.getMyRepairHistory(40L);

        assertEquals(1, history.size());
        assertEquals("CMP-100", history.get(0).getComplaintNumber());
        assertEquals("Blown fuse", history.get(0).getDiagnosis());
        assertTrue(history.get(0).isWarrantyCovered());
    }

    @Test
    void getMyProfile_success() {

        when(customerRepository.findByUser_Id(40L))
                .thenReturn(Optional.of(customer));

        CustomerResponse resp =
                customerPortalService.getMyProfile(40L);

        assertEquals("CUS-0001", resp.getCustomerCode());
        assertEquals("Customer One", resp.getFullName());
    }
}
