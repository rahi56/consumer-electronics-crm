# 11 — REST API Documentation

Base URL: `/api` (Swagger UI available at `/swagger-ui.html`, OpenAPI spec at `/v3/api-docs`).  
Authenticated endpoints require header: `Authorization: Bearer <jwt-token>`.

---

## 1. Authentication (`AuthController` — `/api/auth`)

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register a new `CUSTOMER` account and linked `Customer` profile (`201`). |
| `POST` | `/api/auth/login` | Public | Authenticate with `email` & `password`; returns JWT (`200`). |
| `POST` | `/api/auth/change-password` | Authenticated | Change password (`currentPassword`, `newPassword`); clears `mustChangePassword` (`200`). |
| `POST` | `/api/auth/forgot-password` | Public | Generate 6-digit OTP valid for 5 minutes (`200`). |
| `POST` | `/api/auth/verify-otp` | Public | Verify 6-digit OTP for `email` (`200`). |
| `POST` | `/api/auth/reset-password` | Public | Reset password after OTP verification (`200`). |
| `POST` | `/api/auth/logout` | Authenticated | Blacklist current Bearer JWT in memory (`200`). |

**Example — `POST /api/auth/login`:**
```json
{ "email": "user@example.com", "password": "<your-password>" }
```
Response (`200 OK`):
```json
{
  "success": true,
  "message": "Login successful",
  "data": { "token": "<jwt>", "tokenType": "Bearer", "mustChangePassword": false }
}
```

---

## 2. Admin Reports (`AdminReportController` — `/api/admin/reports`)

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| `GET` | `/api/admin/reports/summary` | `ADMIN` | System-wide summary counts (`totalBranches`, `activeBranches`, `totalCustomers`, `activeDutyTechnicians`, `totalComplaints`, `openComplaints`, `inProgressComplaints`, `resolvedComplaints`, `closedComplaints`, `unassignedComplaints`, `averageTechnicianRating`). |

---

## 3. Branches (`BranchController` — `/api/branches`)

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| `POST` | `/api/branches` | `ADMIN` | Create branch (`name`, `code`, `phone`, `email`, `address`, `city`, `state`, `postalCode`, `latitude`, `longitude`) (`201`). |
| `GET` | `/api/branches` | `ADMIN` | List all branches (`200`). |
| `GET` | `/api/branches/{id}` | `ADMIN` | Get branch by ID (`200`). |
| `PUT` | `/api/branches/{id}` | `ADMIN` | Update branch details & coordinates (`200`). |
| `PATCH` | `/api/branches/{id}/deactivate` | `ADMIN` | Deactivate branch (`200`). |
| `PATCH` | `/api/branches/{id}/activate` | `ADMIN` | Activate branch (`200`). |

---

## 4. Branch Managers (`BranchManagerController` — `/api/branches/managers`)

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| `POST` | `/api/branches/managers` | `ADMIN` | Create `BRANCH_MANAGER` (`name`, `username`, `email`, `password`, `phone`, `address`, `city`, `state`, `zip`, optional `branchId`) (`201`). |
| `GET` | `/api/branches/managers/branch/{branchId}` | `ADMIN` | List managers assigned to a branch (`200`). |
| `GET` | `/api/branches/managers/unassigned` | `ADMIN` | List enabled managers in the unassigned pool (`200`). |
| `GET` | `/api/branches/managers/{managerId}` | `ADMIN` | Get manager by ID (`200`). |
| `PUT` | `/api/branches/managers/{managerId}` | `ADMIN` | Update manager details (`200`). |
| `PATCH` | `/api/branches/managers/{managerId}/activate` | `ADMIN` | Enable manager (`200`). |
| `PATCH` | `/api/branches/managers/{managerId}/deactivate` | `ADMIN` | Disable manager (`200`). |
| `PATCH` | `/api/branches/managers/{managerId}/reassign/{newBranchId}` | `ADMIN` | Assign/reassign manager to a branch (`200`). |
| `PATCH` | `/api/branches/managers/{managerId}/unassign` | `ADMIN` | Move manager to unassigned pool (`200`). |

---

## 5. Technicians (`TechnicianController` — `/api/technicians`)

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| `POST` | `/api/technicians` | `ADMIN`, `BRANCH_MANAGER` | Create technician (`name`, `username`, `email`, optional `phone`/`address`/`city`/`state`/`zip`, `branchId` for `ADMIN`). Returns temporary password (`201`). |
| `GET` | `/api/technicians/branch/{branchId}` | `ADMIN`, `BRANCH_MANAGER` | List technicians in branch (`BRANCH_MANAGER` own branch only) (`200`). |
| `GET` | `/api/technicians/{technicianId}` | `ADMIN`, `BRANCH_MANAGER` | Get technician profile by `Technician.id` (`200`). |
| `PUT` | `/api/technicians/{technicianId}` | `ADMIN`, `BRANCH_MANAGER` | Update technician profile (`200`). |
| `PATCH` | `/api/technicians/{technicianId}/activate` | `ADMIN`, `BRANCH_MANAGER` | Enable technician (`200`). |
| `PATCH` | `/api/technicians/{technicianId}/deactivate` | `ADMIN`, `BRANCH_MANAGER` | Disable technician (`200`). |
| `PATCH` | `/api/technicians/{technicianId}/branch/{newBranchId}` | `ADMIN` | Reassign technician to another branch (`200`). |

---

## 6. Technician Duty (`TechnicianDutyController` — `/api/technicians/duty`)

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| `POST` | `/api/technicians/duty/start` | `TECHNICIAN` | Start duty session with `{ "latitude": 23.81, "longitude": 90.41 }` and seed initial GPS (`200`). |
| `POST` | `/api/technicians/duty/end` | `TECHNICIAN` | End duty session with GPS; fails (`409`) if pending offer or active complaint exists (`200`). |
| `GET` | `/api/technicians/duty/status` | `TECHNICIAN` | Get active duty session (`200`) or `204 No Content`. |

---

## 7. Technician Locations (`TechnicianLocationController` — `/api/technicians/location`)

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| `POST` | `/api/technicians/location/update` | `TECHNICIAN` | Submit `{ "latitude": 23.81, "longitude": 90.41, "accuracy": 10.0 }` while on active duty (throttled at `20s`) (`200`). |
| `GET` | `/api/technicians/location/all` | `ADMIN`, `BRANCH_MANAGER` | List active-duty technicians' latest GPS (`BRANCH_MANAGER` scoped to own branch) (`200`). |
| `GET` | `/api/technicians/location/{technicianId}` | `ADMIN`, `BRANCH_MANAGER` | Get latest GPS for a technician (`200` or `204`). |
| `GET` | `/api/technicians/location/{technicianId}/history?dutySessionId={id}&page=0&size=20` | `ADMIN`, `BRANCH_MANAGER` | Paginated GPS history (`size` 1–100) (`200`). |

---

## 8. Technician Assignments (`TechnicianAssignmentController` — `/api/technicians/assignments`)

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| `GET` | `/api/technicians/assignments/pending` | `TECHNICIAN` | List pending assignment offers (`200`). |
| `GET` | `/api/technicians/assignments/history` | `TECHNICIAN` | List all assignment offers for technician (`200`). |
| `POST` | `/api/technicians/assignments/{assignmentId}/accept` | `TECHNICIAN` | Accept pending offer before 5-minute deadline (`200`). |
| `POST` | `/api/technicians/assignments/{assignmentId}/reject` | `TECHNICIAN` | Reject offer and trigger next eligible candidate (`200`). |

---

## 9. Technician Complaints, Repair Records & Parts (`TechnicianComplaintController` — `/api/technicians/complaints`)

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| `GET` | `/api/technicians/complaints/assigned?page=0&size=20` | `TECHNICIAN` | Paginated complaints assigned to technician (`200`). |
| `GET` | `/api/technicians/complaints/{complaintId}/history` | `TECHNICIAN` | View complaint history (`200`). |
| `POST` | `/api/technicians/complaints/{complaintId}/start` | `TECHNICIAN` | Move `OPEN`/`UNDER_REVIEW`/`REOPENED` → `IN_PROGRESS` (`200`). |
| `POST` | `/api/technicians/complaints/{complaintId}/notes` | `TECHNICIAN` | Add repair notes (`{ "reason": "..." }`) while `IN_PROGRESS` (`200`). |
| `POST` | `/api/technicians/complaints/{complaintId}/resolve` | `TECHNICIAN` | Mark `IN_PROGRESS` → `RESOLVED` (`{ "resolutionNotes": "..." }`) (`200`). |
| `POST` | `/api/technicians/complaints/{complaintId}/repair-records` | `TECHNICIAN` | Create `RepairRecord` (`diagnosis`, `repairNotes`, `warrantyCovered`) (`200`). |
| `GET` | `/api/technicians/complaints/{complaintId}/repair-records` | `TECHNICIAN` | List repair records for complaint (`200`). |
| `POST` | `/api/technicians/complaints/{complaintId}/repair-records/{repairRecordId}/parts` | `TECHNICIAN` | Log `RepairPartUsage` (`partName`, `partSku`, `serialNumber`, `quantity`, `action`, `reason`, `oldPartCondition`, `newPartCondition`, `warrantyCovered`) (`200`). |
| `GET` | `/api/technicians/complaints/{complaintId}/repair-records/{repairRecordId}/parts` | `TECHNICIAN` | List parts logged on repair record (`200`). |

---

## 10. Manager Complaints (`ManagerComplaintController` — `/api/manager/complaints`)

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| `GET` | `/api/manager/complaints?page=0&size=20` | `BRANCH_MANAGER` | Paginated complaints assigned to manager (`200`). |
| `GET` | `/api/manager/complaints/unassigned?page=0&size=20` | `BRANCH_MANAGER` | Paginated complaints requiring manual intervention (`200`). |
| `GET` | `/api/manager/complaints/{complaintId}/offers` | `BRANCH_MANAGER` | List assignment offers for complaint (`200`). |
| `GET` | `/api/manager/complaints/{complaintId}/history` | `BRANCH_MANAGER` | View complaint history (`200`). |
| `POST` | `/api/manager/complaints/{complaintId}/auto-assign` | `BRANCH_MANAGER` | Trigger nearest-technician auto-assignment (`200` or `409`). |
| `POST` | `/api/manager/complaints/{complaintId}/assign-technician` | `BRANCH_MANAGER` | Manually assign eligible technician (`{ "technicianId": 30 }`) (`200`). |
| `POST` | `/api/manager/complaints/{complaintId}/reassign` | `BRANCH_MANAGER` | Reassign complaint to another eligible technician (`200`). |
| `POST` | `/api/manager/complaints/{complaintId}/review` | `BRANCH_MANAGER` | Move `OPEN`/`REOPENED` → `UNDER_REVIEW` (`{ "reason": "..." }`) (`200`). |
| `POST` | `/api/manager/complaints/{complaintId}/appeal/accept` | `BRANCH_MANAGER` | Accept appeal (`APPEALED` → `REOPENED`) and trigger auto-assignment (`200`). |
| `POST` | `/api/manager/complaints/{complaintId}/appeal/reject` | `BRANCH_MANAGER` | Reject appeal (`APPEALED` → `CLOSED`) (`200`). |
| `POST` | `/api/manager/complaints/{complaintId}/close` | `BRANCH_MANAGER` | Close `RESOLVED` complaint (`200`). |

---

## 11. Customer Portal & Complaints (`CustomerPortalController`, `ComplaintController`, `TechnicianFeedbackController`)

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| `GET` | `/api/customer-portal/profile` | `CUSTOMER` | Get own customer profile (`200`). |
| `PUT` | `/api/customer-portal/profile` | `CUSTOMER` | Update profile (`fullName`, `phone`, `email`, `address`) (`200`). |
| `GET` | `/api/customer-portal/products` | `CUSTOMER` | List registered products with computed `warrantyStatus` (`200`). |
| `POST` | `/api/customer-portal/products` | `CUSTOMER` | Register product (`serialNumber`, `productName`, `model`, `purchaseDate`, optional `warrantyExpiryDate`) (`201`). |
| `GET` | `/api/customer-portal/repairs` | `CUSTOMER` | View repair history (`200`). |
| `POST` | `/api/customer-portal/complaints` | `CUSTOMER` | File complaint (`subject`, `description`, `latitude`, `longitude`) (`201`). |
| `GET` | `/api/customer-portal/complaints` | `CUSTOMER` | List own complaints (`200`). |
| `POST` | `/api/customer-portal/complaints/{complaintId}/reopen` | `CUSTOMER` | Reopen `RESOLVED`/`CLOSED` complaint and re-trigger auto-assignment (`200`). |
| `POST` | `/api/customer-portal/complaints/{complaintId}/appeal` | `CUSTOMER` | Appeal `RESOLVED`/`CLOSED` complaint (`200`). |
| `POST` | `/api/customer-portal/complaints/{complaintId}/close` | `CUSTOMER` | Confirm resolution and close `RESOLVED` complaint (`200`). |
| `GET` | `/api/customer-portal/complaints/{complaintId}/history` | `CUSTOMER` | View complaint history (`200`). |
| `POST` | `/api/customer-portal/complaints/{complaintId}/feedback` | `CUSTOMER` | Submit rating (`1–5`) and `comment` on `RESOLVED`/`CLOSED` complaint (`201`). |
| `GET` | `/api/customer-portal/feedback` | `CUSTOMER` | List feedback submitted by customer (`200`). |
| `GET` | `/api/technicians/{technicianId}/feedback` | `ADMIN`, `BRANCH_MANAGER` | View feedback received by a technician (`200`). |

---

## 12. Staff Customer Management & Test Endpoints (`CustomerController`, `ProtectedController`, `RoleTestController`)

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| `POST` | `/api/customers` | `ADMIN`, `BRANCH_MANAGER` | Create customer profile (`201`). |
| `GET` | `/api/customers` | `ADMIN`, `BRANCH_MANAGER` | List all customers (`200`). |
| `GET` | `/api/customers/{id}` | `ADMIN`, `BRANCH_MANAGER` | Get customer by ID (`200`). |
| `PUT` | `/api/customers/{id}` | `ADMIN`, `BRANCH_MANAGER` | Update customer (`200`). |
| `GET` | `/api/customers/search?keyword=...` | `ADMIN`, `BRANCH_MANAGER` | Search customers (`200`). |
| `PATCH` | `/api/customers/{id}/activate` | `ADMIN`, `BRANCH_MANAGER` | Activate customer (`200`). |
| `PATCH` | `/api/customers/{id}/deactivate` | `ADMIN`, `BRANCH_MANAGER` | Deactivate customer (`200`). |
| `GET` | `/api/test/protected` | Authenticated | Connectivity test (`200`). |
| `GET` | `/api/test/roles/whoami` | Authenticated | Returns username and authorities string used by frontend `AuthContext` (`200`). |
