
package com.rahim.crm.manager.controller;

import com.rahim.crm.manager.dto.BranchManagerRequest;
import com.rahim.crm.manager.dto.BranchManagerResponse;
import com.rahim.crm.manager.dto.BranchManagerUpdateRequest;
import com.rahim.crm.manager.service.BranchManagerService;
import com.rahim.crm.dto.ApiResponse;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/branches/managers")
@Tag(
        name = "Branch Managers",
        description = "Admin management of branch manager accounts"
)
public class BranchManagerController {

    private final BranchManagerService branchManagerService;

    public BranchManagerController(
            BranchManagerService branchManagerService) {
        this.branchManagerService = branchManagerService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BranchManagerResponse>> createManager(
            @Valid @RequestBody BranchManagerRequest request) {

        BranchManagerResponse response =
                branchManagerService.createManager(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Branch manager created successfully",
                        response
                ));
    }

    // Get all managers assigned to a branch.
    @GetMapping("/branch/{branchId}")
    public ResponseEntity<ApiResponse<List<BranchManagerResponse>>> getManagersByBranch(
            @PathVariable Long branchId) {

        List<BranchManagerResponse> managers =
                branchManagerService.getManagersByBranch(branchId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Branch managers retrieved successfully",
                        managers
                )
        );
    }

    // Get enabled managers waiting for branch assignment.
    @GetMapping("/unassigned")
    public ResponseEntity<ApiResponse<List<BranchManagerResponse>>> getUnassignedManagers() {

        List<BranchManagerResponse> managers =
                branchManagerService.getUnassignedManagers();

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Unassigned managers retrieved successfully",
                        managers
                )
        );
    }

    @GetMapping("/{managerId}")
    public ResponseEntity<ApiResponse<BranchManagerResponse>> getManagerById(
            @PathVariable Long managerId) {

        BranchManagerResponse manager =
                branchManagerService.getManagerById(managerId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Branch manager retrieved successfully",
                        manager
                )
        );
    }

    @PatchMapping("/{managerId}/deactivate")
    public ResponseEntity<ApiResponse<BranchManagerResponse>> deactivateManager(
            @PathVariable Long managerId) {

        BranchManagerResponse manager =
                branchManagerService.deactivateManager(managerId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Branch manager deactivated successfully",
                        manager
                )
        );
    }

    @PatchMapping("/{managerId}/activate")
    public ResponseEntity<ApiResponse<BranchManagerResponse>> activateManager(
            @PathVariable Long managerId) {

        BranchManagerResponse manager =
                branchManagerService.activateManager(managerId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Branch manager activated successfully",
                        manager
                )
        );
    }

    @PutMapping("/{managerId}")
    public ResponseEntity<ApiResponse<BranchManagerResponse>> updateManager(
            @PathVariable Long managerId,
            @Valid @RequestBody BranchManagerUpdateRequest request) {

        BranchManagerResponse response =
                branchManagerService.updateManager(managerId, request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Manager updated successfully.",
                        response
                )
        );
    }

    // Assign an enabled manager to an available branch.
    @PatchMapping("/{managerId}/reassign/{newBranchId}")
    public ResponseEntity<ApiResponse<BranchManagerResponse>> reassignManager(
            @PathVariable Long managerId,
            @PathVariable Long newBranchId) {

        BranchManagerResponse response =
                branchManagerService.reassignManager(
                        managerId,
                        newBranchId
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Branch manager assigned successfully.",
                        response
                )
        );
    }

    // Release a manager into the unassigned pool.
    @PatchMapping("/{managerId}/unassign")
    public ResponseEntity<ApiResponse<BranchManagerResponse>> unassignManager(
            @PathVariable Long managerId) {

        BranchManagerResponse response =
                branchManagerService.unassignManager(managerId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Branch manager moved to the unassigned pool.",
                        response
                )
        );
    }
}
