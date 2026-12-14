
package com.rahim.crm.technician.controller;

import com.rahim.crm.technician.dto.TechnicianLocationRequest;
import com.rahim.crm.technician.dto.TechnicianLocationResponse;
import com.rahim.crm.technician.dto.TechnicianLocationHistoryResponse;
import com.rahim.crm.technician.service.TechnicianLocationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/technicians/location")
@Tag(
        name = "Technician Location",
        description = "GPS location updates, live tracking and location history"
)
public class TechnicianLocationController {

    private final TechnicianLocationService locationService;

    public TechnicianLocationController(
            TechnicianLocationService locationService
    ) {
        this.locationService = locationService;
    }

    // Technician: update current GPS location
    @PostMapping("/update")
    @PreAuthorize("hasRole('TECHNICIAN')")
    @Operation(summary = "Update technician GPS location")
    public ResponseEntity<String> updateLocation(
            @Valid @RequestBody TechnicianLocationRequest request
    ) {
        locationService.updateLocation(request);

        return ResponseEntity.ok(
                "Location updated successfully"
        );
    }

    // Admin/Manager: view all accessible technicians' latest locations
    @GetMapping("/all")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_MANAGER')")
    @Operation(summary = "Get all accessible technicians' latest locations")
    public ResponseEntity<List<TechnicianLocationResponse>>
    getAllTechnicianLocations() {

        List<TechnicianLocationResponse> locations =
                locationService.getAllTechnicianLocations();

        return ResponseEntity.ok(locations);
    }

    // Admin/Manager: view latest location of a specific technician
    @GetMapping("/{technicianId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_MANAGER')")
    @Operation(summary = "Get latest location of a technician")
    public ResponseEntity<TechnicianLocationResponse> getLatestLocation(
            @PathVariable Long technicianId
    ) {
        Optional<TechnicianLocationResponse> response =
                locationService.getLatestLocation(technicianId);

        return response
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }


    // Admin/Manager: view paginated location history for a duty session
    @GetMapping("/{technicianId}/history")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_MANAGER')")
    @Operation(summary = "Get technician location history")
    public ResponseEntity<Page<TechnicianLocationHistoryResponse>>
    getLocationHistory(
            @PathVariable Long technicianId,
            @RequestParam(name = "dutySessionId") Long dutySessionId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        if (page < 0 || size < 1 || size > 100) {
            return ResponseEntity.badRequest().build();
        }

        Pageable pageable = PageRequest.of(page, size);

        Page<TechnicianLocationHistoryResponse> history =
                locationService.getLocationHistory(
                        technicianId,
                        dutySessionId,
                        pageable
                );

        return ResponseEntity.ok(history);
    }
}
