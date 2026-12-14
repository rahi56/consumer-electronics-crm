
package com.rahim.crm.manager.service;

import com.rahim.crm.auth.UserRepository;
import com.rahim.crm.manager.dto.BranchManagerRequest;
import com.rahim.crm.manager.dto.BranchManagerResponse;
import com.rahim.crm.manager.dto.BranchManagerUpdateRequest;
import com.rahim.crm.branch.entity.Branch;
import com.rahim.crm.branch.repository.BranchRepository;
import com.rahim.crm.entity.Role;
import com.rahim.crm.entity.User;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class BranchManagerService {

    private final UserRepository userRepository;
    private final BranchRepository branchRepository;
    private final PasswordEncoder passwordEncoder;

    public BranchManagerService(
            UserRepository userRepository,
            BranchRepository branchRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ADMIN creates a manager, optionally assigning a branch.
    @Transactional
    public BranchManagerResponse createManager(BranchManagerRequest request) {

        if (userRepository.existsByUsernameIgnoreCase(request.getUsername())) {
            throw new IllegalArgumentException("Username is already registered.");
        }

        if (userRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new IllegalArgumentException("Email is already registered.");
        }

        Branch branch = null;

        if (request.getBranchId() != null) {
            branch = lockActiveBranch(request.getBranchId());
            ensureBranchHasNoEnabledManager(branch.getId(), null);
        }

        User manager = new User();

        manager.setName(request.getName());
        manager.setUsername(request.getUsername());
        manager.setEmail(request.getEmail());
        manager.setPassword(passwordEncoder.encode(request.getPassword()));
        manager.setPhone(request.getPhone());
        manager.setAddress(request.getAddress());
        manager.setCity(request.getCity());
        manager.setState(request.getState());
        manager.setZip(request.getZip());

        manager.setRole(Role.BRANCH_MANAGER);
        manager.setBranch(branch);
        manager.setEnabled(true);

        return mapToResponse(userRepository.save(manager));
    }

    // ADMIN views all managers assigned to a branch, including disabled managers.
    @Transactional(readOnly = true)
    public List<BranchManagerResponse> getManagersByBranch(Long branchId) {

        branchRepository.findById(branchId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Branch not found."));

        return userRepository.findAllByBranch_IdAndRole(
                        branchId,
                        Role.BRANCH_MANAGER
                )
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // ADMIN views enabled managers waiting for branch assignment.

    @Transactional(readOnly = true)
    public List<BranchManagerResponse> getUnassignedManagers() {

        return userRepository.findAllByBranchIsNullAndRole(Role.BRANCH_MANAGER)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }


    @Transactional(readOnly = true)
    public BranchManagerResponse getManagerById(Long managerId) {

        User manager = findManager(managerId);

        return mapToResponse(manager);
    }

    // Disabling an account does not automatically release its branch.
    @Transactional
    public BranchManagerResponse deactivateManager(Long managerId) {

        User manager = findManagerForUpdate(managerId);

        if (!manager.isEnabled()) {
            return mapToResponse(manager);
        }

        manager.setEnabled(false);

        return mapToResponse(userRepository.save(manager));
    }

    // A manager cannot be activated if another enabled manager occupies the branch.
    @Transactional
    public BranchManagerResponse activateManager(Long managerId) {

        // Lock the manager row first.
        User manager = findManagerForUpdate(managerId);

        if (manager.isEnabled()) {
            return mapToResponse(manager);
        }

        // Lock the assigned branch.
        if (manager.getBranch() != null) {

            Branch branch = lockActiveBranch(manager.getBranch().getId());

            ensureBranchHasNoEnabledManager(
                    branch.getId(),
                    manager.getId()
            );
        }

        manager.setEnabled(true);

        return mapToResponse(userRepository.save(manager));
    }

    // ADMIN updates manager profile information.
    @Transactional
    public BranchManagerResponse updateManager(
            Long managerId,
            BranchManagerUpdateRequest request) {

        // Lock the manager row before updating profile information.
        User manager = findManagerForUpdate(managerId);

        manager.setName(request.getName());
        manager.setPhone(request.getPhone());
        manager.setAddress(request.getAddress());
        manager.setCity(request.getCity());
        manager.setState(request.getState());
        manager.setZip(request.getZip());

        return mapToResponse(userRepository.save(manager));
    }

    // Assign an enabled manager to an empty active branch.
    @Transactional
    public BranchManagerResponse reassignManager(
            Long managerId,
            Long newBranchId) {

        // Lock the manager row first.
        User manager = findManagerForUpdate(managerId);

        if (!manager.isEnabled()) {
            throw new IllegalArgumentException(
                    "Cannot assign a disabled manager. Activate the manager first.");
        }

        // Lock the destination branch.
        Branch newBranch = lockActiveBranch(newBranchId);

        if (manager.getBranch() != null
                && manager.getBranch().getId().equals(newBranchId)) {

            throw new IllegalArgumentException(
                    "Manager is already assigned to this branch.");
        }

        ensureBranchHasNoEnabledManager(
                newBranchId,
                managerId
        );

        manager.setBranch(newBranch);

        return mapToResponse(userRepository.save(manager));
    }

    // Release a manager into the unassigned pool.
    @Transactional
    public BranchManagerResponse unassignManager(Long managerId) {

        // Lock the manager row first.
        User manager = findManagerForUpdate(managerId);

        if (manager.getBranch() == null) {
            throw new IllegalArgumentException(
                    "Manager is already unassigned.");
        }

        // Lock the current branch.
        branchRepository.findByIdForUpdate(manager.getBranch().getId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Branch not found."));

        manager.setBranch(null);

        return mapToResponse(userRepository.save(manager));
    }

    // Find a manager without acquiring a write lock.
    private User findManager(Long managerId) {

        User manager = userRepository.findById(managerId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Manager not found."));

        if (manager.getRole() != Role.BRANCH_MANAGER) {
            throw new IllegalArgumentException(
                    "The requested user is not a Branch Manager.");
        }

        return manager;
    }

    // Find and lock a manager before modifying the record.
    private User findManagerForUpdate(Long managerId) {

        User manager = userRepository.findByIdForUpdate(managerId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Manager not found."));

        if (manager.getRole() != Role.BRANCH_MANAGER) {
            throw new IllegalArgumentException(
                    "The requested user is not a Branch Manager.");
        }

        return manager;
    }

    // Find and lock an active branch.
    private Branch lockActiveBranch(Long branchId) {

        Branch branch = branchRepository.findByIdForUpdate(branchId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Branch not found."));

        if (!branch.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot assign a manager to an inactive branch.");
        }

        return branch;
    }

    // Ensure that a branch has no other enabled manager.
    private void ensureBranchHasNoEnabledManager(
            Long branchId,
            Long excludedManagerId) {

        User existingManager = userRepository
                .findFirstByBranch_IdAndRoleAndEnabledTrue(
                        branchId,
                        Role.BRANCH_MANAGER
                )
                .orElse(null);

        if (existingManager != null
                && !existingManager.getId().equals(excludedManagerId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This branch already has an enabled manager. "
                            + "Unassign the existing manager first."
            );
        }
    }

    // Convert User entity to response DTO.
    private BranchManagerResponse mapToResponse(User manager) {

        Branch branch = manager.getBranch();

        return new BranchManagerResponse(
                manager.getId(),
                manager.getName(),
                manager.getUsername(),
                manager.getEmail(),
                manager.getPhone(),
                manager.getRole(),
                branch != null ? branch.getId() : null,
                branch != null ? branch.getName() : null,
                manager.isEnabled()
        );
    }
}
