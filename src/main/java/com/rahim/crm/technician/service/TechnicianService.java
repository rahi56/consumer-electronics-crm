
package com.rahim.crm.technician.service;

import com.rahim.crm.Security.CustomUserPrincipal;
import com.rahim.crm.auth.UserRepository;
import com.rahim.crm.branch.entity.Branch;
import com.rahim.crm.branch.repository.BranchRepository;
import com.rahim.crm.entity.Role;
import com.rahim.crm.entity.User;
import com.rahim.crm.technician.dto.TechnicianCreateResponse;
import com.rahim.crm.technician.dto.TechnicianRequest;
import com.rahim.crm.technician.dto.TechnicianResponse;
import com.rahim.crm.technician.dto.TechnicianUpdateRequest;
import com.rahim.crm.technician.entity.Technician;
import com.rahim.crm.technician.repository.TechnicianRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
public class TechnicianService {

    private final TechnicianRepository technicianRepository;
    private final BranchRepository branchRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private final SecureRandom secureRandom = new SecureRandom();

    public TechnicianService(
            TechnicianRepository technicianRepository,
            BranchRepository branchRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.technicianRepository = technicianRepository;
        this.branchRepository = branchRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // =====================================================
    // CREATE TECHNICIAN
    // ADMIN: Any active branch, selected by branchId.
    // BRANCH_MANAGER: Own branch only.
    // =====================================================

    @Transactional
    public TechnicianCreateResponse createTechnician(
            TechnicianRequest request) {

        User currentUser = getCurrentUser();

        Branch branch;

        if (currentUser.getRole() == Role.ADMIN) {

            if (request.getBranchId() == null) {
                throw new IllegalArgumentException(
                        "Branch ID is required for ADMIN.");
            }

            branch = branchRepository.findById(request.getBranchId())
                    .orElseThrow(() ->
                            new IllegalArgumentException("Branch not found."));

        } else if (currentUser.getRole() == Role.BRANCH_MANAGER) {

            branch = currentUser.getBranch();

            if (branch == null) {
                throw new AccessDeniedException(
                        "You are not assigned to any branch.");
            }

        } else {
            throw new AccessDeniedException(
                    "Only ADMIN or BRANCH_MANAGER can create technicians.");
        }

        if (!branch.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot assign technician to an inactive branch.");
        }

        String name = request.getName().trim();
        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        String phone = trimOrEmpty(request.getPhone());
        String address = trimOrEmpty(request.getAddress());
        String city = trimOrEmpty(request.getCity());
        String state = trimOrEmpty(request.getState());
        String zip = trimOrEmpty(request.getZip());

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Username already exists.");
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists.");
        }

        String temporaryPassword = generateTemporaryPassword();

        // 1. Create authentication account.
        User user = new User();

        user.setName(name);
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(
                passwordEncoder.encode(temporaryPassword));
        user.setPhone(phone);
        user.setAddress(address);
        user.setCity(city);
        user.setState(state);
        user.setZip(zip);

        user.setRole(Role.TECHNICIAN);

        // Keep User.branch synchronized with Technician.branch
        // for existing duty and assignment workflows.
        user.setBranch(branch);

        user.setEnabled(true);
        user.setMustChangePassword(true);

        user = userRepository.saveAndFlush(user);

        // 2. Create technician profile with a temporary unique technicianId
        // so NOT NULL / UNIQUE constraints are satisfied before ID generation.
        Technician profile = new Technician();

        profile.setUser(user);
        profile.setBranch(branch);
        profile.setTechnicianId("TEMP-" + UUID.randomUUID());

        profile.setPhone(phone);
        profile.setAddress(address);
        profile.setCity(city);
        profile.setState(state);
        profile.setZip(zip);

        profile = technicianRepository.saveAndFlush(profile);

        // 3. Generate profile technician ID and sync to User.
        String technicianId =
                String.format("TECH-%06d", profile.getId());

        profile.setTechnicianId(technicianId);
        user.setTechnicianId(technicianId);

        userRepository.save(user);
        profile = technicianRepository.save(profile);

        return new TechnicianCreateResponse(
                profile.getId(),
                profile.getTechnicianId(),
                user.getName(),
                user.getUsername(),
                user.getEmail(),
                temporaryPassword,
                branch.getId(),
                branch.getName()
        );
    }

    // =====================================================
    // GET TECHNICIANS BY BRANCH
    // =====================================================

    @Transactional(readOnly = true)
    public List<TechnicianResponse> getTechniciansByBranch(
            Long branchId) {

        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Branch not found."));

        ensureCanAccessBranch(branch);

        List<Technician> technicians =
                technicianRepository.findAllByBranch_Id(branchId);

        return technicians.stream()
                .map(this::mapToResponse)
                .toList();
    }

    // =====================================================
    // GET TECHNICIAN BY ID
    // =====================================================

    @Transactional(readOnly = true)
    public TechnicianResponse getTechnicianById(
            Long technicianId) {

        Technician technician = findTechnician(technicianId);

        ensureCanManageTechnician(technician);

        return mapToResponse(technician);
    }

    // =====================================================
    // UPDATE TECHNICIAN
    // =====================================================

    @Transactional
    public TechnicianResponse updateTechnician(
            Long technicianId,
            TechnicianUpdateRequest request) {

        Technician profile = findTechnician(technicianId);

        ensureCanManageTechnician(profile);

        User user = profile.getUser();

        // Authentication account data.
        user.setName(request.getName());

        // Technician profile data.
        profile.setPhone(request.getPhone());
        profile.setAddress(request.getAddress());
        profile.setCity(request.getCity());
        profile.setState(request.getState());
        profile.setZip(request.getZip());

        userRepository.save(user);
        profile = technicianRepository.save(profile);

        return mapToResponse(profile);
    }

    // =====================================================
    // DEACTIVATE TECHNICIAN
    // =====================================================

    @Transactional
    public TechnicianResponse deactivateTechnician(
            Long technicianId) {

        Technician profile = findTechnician(technicianId);

        ensureCanManageTechnician(profile);

        User user = profile.getUser();
        user.setEnabled(false);

        userRepository.save(user);

        return mapToResponse(profile);
    }

    // =====================================================
    // ACTIVATE TECHNICIAN
    // =====================================================

    @Transactional
    public TechnicianResponse activateTechnician(
            Long technicianId) {

        Technician profile = findTechnician(technicianId);

        ensureCanManageTechnician(profile);

        Branch branch = profile.getBranch();

        if (branch == null || !branch.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot activate a technician assigned to an inactive branch.");
        }

        User user = profile.getUser();

        // Keep branch synchronized.
        user.setBranch(branch);
        user.setEnabled(true);

        userRepository.save(user);

        return mapToResponse(profile);
    }

    // =====================================================
    // REASSIGN TECHNICIAN
    // ADMIN ONLY
    // =====================================================

    @Transactional
    public TechnicianResponse reassignTechnician(
            Long technicianId,
            Long newBranchId) {

        User currentUser = getCurrentUser();

        if (currentUser.getRole() != Role.ADMIN) {
            throw new AccessDeniedException(
                    "Only ADMIN can reassign technicians.");
        }

        Technician profile = findTechnician(technicianId);

        Branch newBranch = branchRepository.findById(newBranchId)
                .orElseThrow(() ->
                        new IllegalArgumentException("New branch not found."));

        if (!newBranch.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot assign technician to an inactive branch.");
        }

        // Update profile branch.
        profile.setBranch(newBranch);

        // Keep existing assignment/duty workflows compatible.
        User user = profile.getUser();
        user.setBranch(newBranch);

        userRepository.save(user);
        profile = technicianRepository.save(profile);

        return mapToResponse(profile);
    }

    // =====================================================
    // AUTHORIZATION HELPERS
    // =====================================================

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null ||
                !(authentication.getPrincipal()
                        instanceof CustomUserPrincipal principal)) {

            throw new AccessDeniedException(
                    "Authenticated user not found.");
        }

        return userRepository.findById(principal.getId())
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "User account no longer exists."));
    }

    private void ensureCanAccessBranch(Branch targetBranch) {

        User currentUser = getCurrentUser();

        if (currentUser.getRole() == Role.ADMIN) {
            return;
        }

        if (currentUser.getRole() == Role.BRANCH_MANAGER) {

            Branch managerBranch = currentUser.getBranch();

            if (managerBranch != null &&
                    targetBranch != null &&
                    Objects.equals(
                            managerBranch.getId(),
                            targetBranch.getId())) {

                return;
            }
        }

        throw new AccessDeniedException(
                "You do not have permission to access this branch.");
    }

    private void ensureCanManageTechnician(Technician technician) {

        if (technician.getUser() == null ||
                technician.getUser().getRole() != Role.TECHNICIAN) {

            throw new IllegalArgumentException(
                    "The requested profile is not linked to a technician account.");
        }

        ensureCanAccessBranch(technician.getBranch());
    }

    private Technician findTechnician(Long technicianId) {

        return technicianRepository.findById(technicianId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Technician not found."));
    }

    // =====================================================
    // RESPONSE MAPPER
    // =====================================================

    private TechnicianResponse mapToResponse(Technician profile) {

        User user = profile.getUser();
        Branch branch = profile.getBranch();

        return new TechnicianResponse(
                profile.getId(),
                profile.getTechnicianId(),
                user.getName(),
                user.getUsername(),
                user.getEmail(),
                profile.getPhone(),
                branch != null ? branch.getId() : null,
                branch != null ? branch.getName() : null,
                user.isEnabled()
        );
    }

    // =====================================================
    // TEMPORARY PASSWORD GENERATOR
    // =====================================================

    private String generateTemporaryPassword() {

        String characters =
                "ABCDEFGHIJKLMNOPQRSTUVWXYZ" +
                        "abcdefghijklmnopqrstuvwxyz" +
                        "0123456789" +
                        "!@#$%&*";

        StringBuilder password = new StringBuilder();

        for (int i = 0; i < 16; i++) {

            int index = secureRandom.nextInt(characters.length());

            password.append(characters.charAt(index));
        }

        return password.toString();
    }



    private String trimOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }

}
