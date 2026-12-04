
package com.rahim.crm.technician.controller;

import com.rahim.crm.technician.dto.TechnicianLocationRequest;
import com.rahim.crm.technician.dto.TechnicianLocationResponse;
import com.rahim.crm.technician.service.TechnicianLocationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/technicians/location")
@Tag(name = "Technician Location", description = "GPS location updates and location history")
public class TechnicianLocationController {

    private final TechnicianLocationService locationService;

    public TechnicianLocationController(
            TechnicianLocationService locationService
    ) {
        this.locationService = locationService;
    }

    // Technician: update GPS location
    @PostMapping("/update")
    @PreAuthorize("hasRole('TECHNICIAN')")
    public ResponseEntity<String> updateLocation(
            @Valid @RequestBody TechnicianLocationRequest request
    ) {
        locationService.updateLocation(request);

        return ResponseEntity.ok(
                "Location updated successfully"
        );
    }
    // Manager/Admin: view latest technician location
    @GetMapping("/{technicianId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_MANAGER')")
    public ResponseEntity<TechnicianLocationResponse> getLatestLocation(
            @PathVariable Long technicianId
    ) {
        Optional<TechnicianLocationResponse> response =
                locationService.getLatestLocation(technicianId);

        return response
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    // Manager/Admin: view paginated location history for a duty session
    @GetMapping("/{technicianId}/history")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_MANAGER')")
    public ResponseEntity<org.springframework.data.domain.Page<com.rahim.crm.technician.dto.TechnicianLocationHistoryResponse>> getLocationHistory(
            @PathVariable Long technicianId,
            @RequestParam(name = "dutySessionId") Long dutySessionId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, size);
        org.springframework.data.domain.Page<com.rahim.crm.technician.dto.TechnicianLocationHistoryResponse> history =
                locationService.getLocationHistory(technicianId, dutySessionId, pageable);
        return ResponseEntity.ok(history);
    }
}
