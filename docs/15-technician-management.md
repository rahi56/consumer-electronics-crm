# 15 — Technician Management

## Dual Identity Model (`User` + `Technician`)
- **`User` (`users` table):** Authentication identity (`email`, `username`, `password`, `role = TECHNICIAN`, `enabled`, `mustChangePassword`, `branch_id`, `technicianId`). `User.id` is used in duty sessions, GPS records, assignment offers, complaints, repair records, and feedback.
- **`Technician` (`technician_profiles` table):** Profile record (`technicianId` formatted as `TECH-%06d`, `phone`, `address`, `city`, `state`, `zip`, `branch_id`). `Technician.id` is used for `/api/technicians/{technicianId}` CRUD endpoints.

## Registration & Lifecycle (`TechnicianService`)
1. **Who Can Register:** `ADMIN` (must specify `branchId`) and `BRANCH_MANAGER` (automatically uses `currentUser.getBranch()`, ignoring any supplied `branchId`).
2. **Temporary Credentials:** Generates a 16-character `SecureRandom` temporary password, encodes it with BCrypt, and sets `mustChangePassword = true`.
3. **ID Generation:** Inserts `Technician` with a temporary unique `TEMP-<UUID>` to satisfy `NOT NULL` / `UNIQUE`, then updates both `Technician.technicianId` and `User.technicianId` to `TECH-%06d`.
4. **Branch Synchronization:** Both `createTechnician` and `reassignTechnician` (`ADMIN` only) keep `User.branch` and `Technician.branch` synchronized.
