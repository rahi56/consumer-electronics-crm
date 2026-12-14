
package com.rahim.crm.technician.controller;

import com.rahim.crm.dto.ApiResponse;
import com.rahim.crm.technician.dto.*;
import com.rahim.crm.technician.service.TechnicianService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/technicians")
@Tag(
        name = "Technicians",
        description = "Technician profile and account management"
)
public class TechnicianController {

    private final TechnicianService technicianService;

    public TechnicianController(TechnicianService technicianService) {
        this.technicianService = technicianService;
    }

    // =====================================================
    // CREATE TECHNICIAN
    // =====================================================

    @PostMapping
    public ResponseEntity<ApiResponse<TechnicianCreateResponse>>
    createTechnician(
            @Valid @RequestBody TechnicianRequest request) {

        TechnicianCreateResponse response =
                technicianService.createTechnician(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Technician account created successfully.",
                        response
                ));
    }

    // =====================================================
    // GET TECHNICIANS BY BRANCH
    // =====================================================

    @GetMapping("/branch/{branchId}")
    public ResponseEntity<ApiResponse<List<TechnicianResponse>>>
    getTechniciansByBranch(
            @PathVariable Long branchId) {

        List<TechnicianResponse> response =
                technicianService.getTechniciansByBranch(branchId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Technicians retrieved successfully.",
                        response
                )
        );
    }

    // =====================================================
    // GET TECHNICIAN BY ID
    // =====================================================

    @GetMapping("/{technicianId}")
    public ResponseEntity<ApiResponse<TechnicianResponse>>
    getTechnicianById(
            @PathVariable Long technicianId) {

        TechnicianResponse response =
                technicianService.getTechnicianById(technicianId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Technician retrieved successfully.",
                        response
                )
        );
    }

    // =====================================================
    // UPDATE TECHNICIAN
    // =====================================================

    @PutMapping("/{technicianId}")
    public ResponseEntity<ApiResponse<TechnicianResponse>>
    updateTechnician(
            @PathVariable Long technicianId,
            @Valid @RequestBody TechnicianUpdateRequest request) {

        TechnicianResponse response =
                technicianService.updateTechnician(
                        technicianId,
                        request
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Technician updated successfully.",
                        response
                )
        );
    }

    // =====================================================
    // DEACTIVATE TECHNICIAN
    // =====================================================

    @PatchMapping("/{technicianId}/deactivate")
    public ResponseEntity<ApiResponse<TechnicianResponse>>
    deactivateTechnician(
            @PathVariable Long technicianId) {

        TechnicianResponse response =
                technicianService.deactivateTechnician(technicianId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Technician account deactivated successfully.",
                        response
                )
        );
    }

    // =====================================================
    // ACTIVATE TECHNICIAN
    // =====================================================

    @PatchMapping("/{technicianId}/activate")
    public ResponseEntity<ApiResponse<TechnicianResponse>>
    activateTechnician(
            @PathVariable Long technicianId) {

        TechnicianResponse response =
                technicianService.activateTechnician(technicianId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Technician account activated successfully.",
                        response
                )
        );
    }

    // =====================================================
    // REASSIGN TECHNICIAN
    // ADMIN ONLY
    // =====================================================

    @PatchMapping("/{technicianId}/branch/{newBranchId}")
    public ResponseEntity<ApiResponse<TechnicianResponse>>
    reassignTechnician(
            @PathVariable Long technicianId,
            @PathVariable Long newBranchId) {

        TechnicianResponse response =
                technicianService.reassignTechnician(
                        technicianId,
                        newBranchId
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Technician reassigned successfully.",
                        response
                )
        );
    }
/*@GetMapping("/locations")
public ResponseEntity<ApiResponse<List<TechnicianLocationResponse>>>
getTechnicianLocations() {

    List<TechnicianLocationResponse> locations =
            technicianService.getTechnicianLocations();

    return ResponseEntity.ok(
            ApiResponse.success(
                    "Technician locations retrieved successfully",
                    locations
            )
    );
}*/


}
