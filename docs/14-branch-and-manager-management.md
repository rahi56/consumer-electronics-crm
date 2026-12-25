# 14 — Branch & Manager Management

## Branch Management (`BranchService` / `BranchController`)
- `ADMIN`-only CRUD on `/api/branches`.
- Stores unique `code`, contact info, `active` flag, and `latitude`/`longitude` coordinates used by the Haversine branch-routing engine.
- Branches can be activated or deactivated (`PATCH /api/branches/{id}/activate|deactivate`) without deleting historical complaints or repair records.

## Branch Manager Management (`BranchManagerService` / `BranchManagerController`)
- `ADMIN`-only CRUD on `/api/branches/managers`.
- Managers are `User` records with `role = Role.BRANCH_MANAGER` and `mustChangePassword = true` upon creation.
- **Unassigned Pool:** A manager can be created without a `branchId` or moved to the pool via `PATCH /api/branches/managers/{managerId}/unassign`, then assigned/reassigned via `PATCH /api/branches/managers/{managerId}/reassign/{newBranchId}`.
- **Branch Isolation:** Managers can only view/manage complaints (`assignedManager.id == principal.getId()`), technicians (`user.branch.id`), and live GPS locations belonging to their own assigned branch.
