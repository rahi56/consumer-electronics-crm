
package com.rahim.crm.customer.controller;

import com.rahim.crm.Security.CustomUserPrincipal;
import com.rahim.crm.complaint.dto.RepairRecordResponse;
import com.rahim.crm.customer.dto.CustomerResponse;
import com.rahim.crm.customer.dto.CustomerUpdateRequest;
import com.rahim.crm.customer.dto.RegisterProductRequest;
import com.rahim.crm.customer.dto.RegisteredProductResponse;
import com.rahim.crm.customer.service.CustomerPortalService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customer-portal")
@PreAuthorize("hasRole('CUSTOMER')")
@Tag(name = "Customer Portal", description = "Customer profile, registered products, warranty status, and repair history")
public class CustomerPortalController {

    private final CustomerPortalService customerPortalService;

    public CustomerPortalController(
            CustomerPortalService customerPortalService) {
        this.customerPortalService = customerPortalService;
    }

    @GetMapping("/profile")
    public CustomerResponse getMyProfile(
            @AuthenticationPrincipal CustomUserPrincipal principal) {

        return customerPortalService.getMyProfile(principal.getId());
    }


    @PutMapping("/profile")
    public ResponseEntity<CustomerResponse> updateMyProfile(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody CustomerUpdateRequest request) {

        CustomerResponse response =
                customerPortalService.updateMyProfile(
                        principal.getId(),
                        request
                );

        return ResponseEntity.ok(response);
    }


    @GetMapping("/products")
    public List<RegisteredProductResponse> getMyProducts(
            @AuthenticationPrincipal CustomUserPrincipal principal) {

        return customerPortalService.getMyProducts(principal.getId());
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisteredProductResponse registerProduct(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody RegisterProductRequest request) {

        return customerPortalService.registerProduct(principal.getId(), request);
    }

    @GetMapping("/repairs")
    public List<RepairRecordResponse> getMyRepairHistory(
            @AuthenticationPrincipal CustomUserPrincipal principal) {

        return customerPortalService.getMyRepairHistory(principal.getId());
    }

}
