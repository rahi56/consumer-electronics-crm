# 02 — Requirements & Features

## Functional Requirements (Verified Against Source Code)

| Domain | Implemented Features | Source Modules |
|---|---|---|
| **Authentication & Account Security** | Customer self-registration, JWT login, BCrypt password hashing, forced first-login password change (`FirstLoginPasswordChangeFilter`), OTP password reset (`PasswordResetOtp`), in-memory JWT blacklisting on logout. | `auth`, `Security`, `config` |
| **Branch & Manager Management** | Admin CRUD for `Branch` (with coordinates & activate/deactivate), Admin CRUD for `BRANCH_MANAGER` accounts, unassigned manager pool, branch assignment/unassignment. | `branch`, `manager` |
| **Customer Portal** | Profile view/update, product registration (`RegisteredProduct` with unique `serialNumber`), warranty status calculation (`ACTIVE`, `EXPIRED`, `NOT_AVAILABLE`), repair history view. | `customer` |
| **Complaint Lifecycle** | Submit complaint with GPS (`OPEN`), track history, reopen (`REOPENED`), appeal (`APPEALED`), customer/manager closure (`CLOSED`), manager review (`UNDER_REVIEW`), appeal accept/reject. | `complaint` |
| **Automatic Assignment Engine** | Haversine nearest active branch + enabled manager selection; bulk eligibility filtering (enabled, branch match, active duty, fresh GPS <= 120s, no active complaint, no pending offer, cycle-aware exclusion); weighted scoring (`80%` distance, `15%` 24h workload, `5%` 7d fairness); 5-minute offer deadline; 30s expiration scheduler; manager fallback queue. | `complaint`, `technician` |
| **Duty & GPS Tracking** | Start/end duty sessions with GPS, guard preventing duty end with active complaint or pending offer, 20s GPS write throttling, 120s staleness check, live map (`Leaflet`) with branch-scoped access and session GPS history pagination. | `technician` |
| **Repair & Parts Tracking** | Start work (`IN_PROGRESS`), progress notes, `RepairRecord` creation (`PENDING` → `COMPLETED` on resolution), `RepairPartUsage` tracking (`USED`, `REPLACED`, `REMOVED`), complaint resolution (`RESOLVED`). | `repair`, `complaint`, `technician` |
| **Technician Feedback** | Customer 1–5 star rating and comment on `RESOLVED`/`CLOSED` complaints; one feedback per complaint enforced by `uk_feedback_complaint`. | `technician` |
| **Admin Reporting** | System-wide metrics (`GET /api/admin/reports/summary`): branches, customers, active-duty technicians, complaint counts by status, unassigned complaints, overall average rating. | `controller`, `service`, `dto` |

## Non-Functional Requirements
- **Concurrency Safety:** Pessimistic write locks (`LockModeType.PESSIMISTIC_WRITE`) on `Complaint`, `User`, `Branch`, `TechnicianAssignment`, and active `TechnicianDutySession` rows during assignment and duty transitions.
- **Request Tracing:** `RequestCorrelationFilter` attaches `X-Request-Id` to response headers and SLF4J MDC (`requestId`).
- **API Documentation:** SpringDoc OpenAPI (`/swagger-ui.html`, `/v3/api-docs`) configured in `OpenApiConfig`.
- **Observability:** Spring Boot Actuator exposes `/actuator/health` and `/actuator/info`.
