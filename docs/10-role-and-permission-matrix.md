# 10 — Role & Permission Matrix

Permissions are enforced at two layers: URL matchers in `SecurityConfig` and method-level `@PreAuthorize` annotations, plus branch/ownership checks in services.

## Endpoint Access Matrix

| Endpoint Group | Public | `CUSTOMER` | `TECHNICIAN` | `BRANCH_MANAGER` | `ADMIN` | Branch / Ownership Scope |
|---|---|---|---|---|---|---|
| `POST /api/auth/register`, `/login`, `/forgot-password`, `/verify-otp`, `/reset-password` | Yes | Yes | Yes | Yes | Yes | Public auth endpoints |
| `POST /api/auth/change-password`, `/logout` | No | Yes | Yes | Yes | Yes | Authenticated user only |
| `/swagger-ui/**`, `/v3/api-docs/**`, `/actuator/health`, `/actuator/info` | Yes | Yes | Yes | Yes | Yes | Public docs & health |
| `/api/branches/**` (except `/api/branches/managers/**` handled under `/api/branches/**`) | No | No | No | No | Yes | System-wide (`ADMIN` only) |
| `POST /api/customers`, `GET/PUT/PATCH /api/customers/**` | No | No | No | Yes | Yes | Staff customer management |
| `/api/customer-portal/**` (profile, products, repairs, complaints, feedback) | No | Yes | No | No | No | Own `Customer` records only (`principal.getId()`) |
| `POST/GET/PUT/PATCH /api/technicians` & `/branch/{branchId}` & `/{id}` & `/activate` & `/deactivate` | No | No | No | Yes | Yes | `BRANCH_MANAGER` restricted to own branch in `TechnicianService` |
| `PATCH /api/technicians/{id}/branch/{newBranchId}` | No | No | No | No | Yes | `ADMIN` only in `TechnicianService.reassignTechnician` |
| `/api/technicians/duty/**` | No | No | Yes | No | No | Own duty sessions only |
| `POST /api/technicians/location/update` | No | No | Yes | No | No | Own active duty session only |
| `GET /api/technicians/location/all`, `/{technicianId}`, `/{technicianId}/history` | No | No | No | Yes | Yes | `BRANCH_MANAGER` restricted to own branch in `TechnicianLocationService` |
| `/api/technicians/assignments/**` | No | No | Yes | No | No | Own offers only |
| `/api/technicians/complaints/**` | No | No | Yes | No | No | Assigned complaints only |
| `GET /api/technicians/{technicianId}/feedback` | No | No | No | Yes | Yes | Feedback viewing |
| `/api/manager/complaints/**` | No | No | No | Yes | No | Assigned branch manager only (`assignedManager.id == principal.getId()`) |
| `GET /api/admin/reports/summary` | No | No | No | No | Yes | System-wide (`ADMIN` only) |
