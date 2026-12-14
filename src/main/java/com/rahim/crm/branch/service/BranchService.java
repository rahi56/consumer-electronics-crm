
package com.rahim.crm.branch.service;

import com.rahim.crm.auth.UserRepository;
import com.rahim.crm.branch.dto.BranchManagerSummary;
import com.rahim.crm.branch.dto.BranchRequest;
import com.rahim.crm.branch.dto.BranchResponse;
import com.rahim.crm.branch.entity.Branch;
import com.rahim.crm.branch.repository.BranchRepository;
import com.rahim.crm.entity.Role;
import com.rahim.crm.entity.User;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class BranchService {

    private final BranchRepository branchRepository;
    private final UserRepository userRepository;

    public BranchService(
            BranchRepository branchRepository,
            UserRepository userRepository
    ) {
        this.branchRepository = branchRepository;
        this.userRepository = userRepository;
    }

    // Create a new branch
    public BranchResponse createBranch(BranchRequest request) {

        if (branchRepository.existsByCode(request.getCode())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Branch code already exists"
            );
        }

        Branch branch = new Branch();

        branch.setName(request.getName());
        branch.setCode(request.getCode());
        branch.setPhone(request.getPhone());
        branch.setEmail(request.getEmail());
        branch.setAddress(request.getAddress());
        branch.setCity(request.getCity());
        branch.setState(request.getState());
        branch.setPostalCode(request.getPostalCode());

        // Set branch coordinates
        branch.setLatitude(request.getLatitude());
        branch.setLongitude(request.getLongitude());

        Branch savedBranch = branchRepository.save(branch);

        return mapToResponse(
                savedBranch,
                findEnabledManager(savedBranch.getId())
        );
    }

    // Get all branches
    @Transactional(readOnly = true)
    public List<BranchResponse> getAllBranches() {

        List<Branch> branches = branchRepository.findAll();

        // Fetch all enabled branch managers in one query.
        List<User> managers = userRepository.findAllByRoleAndEnabledTrue(
                Role.BRANCH_MANAGER
        );

        // Map managers by their assigned branch ID.
        Map<Long, User> managerMap = new HashMap<>();

        for (User manager : managers) {
            if (manager.getBranch() != null) {
                managerMap.put(
                        manager.getBranch().getId(),
                        manager
                );
            }
        }

        return branches.stream()
                .map(branch -> mapToResponse(
                        branch,
                        managerMap.get(branch.getId())
                ))
                .toList();
    }

    // Get branch by ID
    @Transactional(readOnly = true)
    public BranchResponse getBranchById(Long id) {

        Branch branch = branchRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Branch not found with ID: " + id
                ));

        return mapToResponse(
                branch,
                findEnabledManager(branch.getId())
        );
    }

    // Update branch information
    public BranchResponse updateBranch(Long id, BranchRequest request) {

        Branch branch = branchRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Branch not found with ID: " + id
                ));

        branchRepository.findByCode(request.getCode())
                .ifPresent(existingBranch -> {
                    if (!existingBranch.getId().equals(id)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Branch code already exists"
                        );
                    }
                });

        branch.setName(request.getName());
        branch.setCode(request.getCode());
        branch.setPhone(request.getPhone());
        branch.setEmail(request.getEmail());
        branch.setAddress(request.getAddress());
        branch.setCity(request.getCity());
        branch.setState(request.getState());
        branch.setPostalCode(request.getPostalCode());

        // Update branch coordinates
        branch.setLatitude(request.getLatitude());
        branch.setLongitude(request.getLongitude());

        Branch updatedBranch = branchRepository.save(branch);

        return mapToResponse(
                updatedBranch,
                findEnabledManager(updatedBranch.getId())
        );
    }

    // Deactivate branch
    public BranchResponse deactivateBranch(Long id) {

        Branch branch = branchRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Branch not found with ID: " + id
                ));

        branch.setActive(false);

        Branch updatedBranch = branchRepository.save(branch);

        return mapToResponse(
                updatedBranch,
                findEnabledManager(updatedBranch.getId())
        );
    }

    // Reactivate branch
    public BranchResponse activateBranch(Long id) {

        Branch branch = branchRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Branch not found with ID: " + id
                ));

        branch.setActive(true);

        Branch updatedBranch = branchRepository.save(branch);

        return mapToResponse(
                updatedBranch,
                findEnabledManager(updatedBranch.getId())
        );
    }

    // Find the currently enabled manager assigned to a branch
    private User findEnabledManager(Long branchId) {

        return userRepository.findFirstByBranch_IdAndRoleAndEnabledTrue(
                branchId,
                Role.BRANCH_MANAGER
        ).orElse(null);
    }

    // Convert Entity into Response DTO
    private BranchResponse mapToResponse(Branch branch, User manager) {

        BranchManagerSummary managerSummary = null;
        String assignmentStatus = "UNASSIGNED";

        if (manager != null) {

            managerSummary = new BranchManagerSummary(
                    manager.getId(),
                    manager.getName(),
                    manager.getUsername(),
                    manager.getEmail(),
                    manager.getPhone(),
                    manager.isEnabled()
            );

            assignmentStatus = "ASSIGNED";
        }

        return new BranchResponse(
                branch.getId(),
                branch.getName(),
                branch.getCode(),
                branch.getPhone(),
                branch.getEmail(),
                branch.getAddress(),
                branch.getCity(),
                branch.getState(),
                branch.getPostalCode(),
                branch.getLatitude(),
                branch.getLongitude(),
                branch.isActive(),
                branch.getCreatedAt(),
                branch.getUpdatedAt(),
                managerSummary,
                assignmentStatus
        );
    }
}
