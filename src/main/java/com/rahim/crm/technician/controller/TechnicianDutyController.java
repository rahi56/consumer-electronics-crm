
package com.rahim.crm.technician.controller;

import com.rahim.crm.technician.dto.TechnicianDutyRequest;
import com.rahim.crm.technician.dto.TechnicianDutyResponse;
import com.rahim.crm.technician.service.TechnicianDutyService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Optional;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/technicians/duty")
@PreAuthorize("hasRole('TECHNICIAN')")
@Tag(name = "Technician Duty", description = "Technician duty session start, end, and status")
public class TechnicianDutyController {

    private final TechnicianDutyService dutyService;

    public TechnicianDutyController(
            TechnicianDutyService dutyService
    ) {
        this.dutyService = dutyService;
    }

    @PostMapping("/start")
    public ResponseEntity<TechnicianDutyResponse> startDuty(
            @Valid @RequestBody TechnicianDutyRequest request
    ) {
        return ResponseEntity.ok(
                dutyService.startDuty(request)
        );
    }

    @PostMapping("/end")
    public ResponseEntity<TechnicianDutyResponse> endDuty(
            @Valid @RequestBody TechnicianDutyRequest request
    ) {
        return ResponseEntity.ok(
                dutyService.endDuty(request)
        );
    }


    @GetMapping("/status")
    public ResponseEntity<TechnicianDutyResponse> getCurrentDutyStatus() {

        Optional<TechnicianDutyResponse> response =
                dutyService.getCurrentDutyStatus();

        return response
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }




}

