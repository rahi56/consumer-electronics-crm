# Consumer Electronics CRM – Backend

Spring Boot 3.5.0 (Java 21, MySQL, Spring Security + JWT, Spring Data JPA) backend for the Consumer Electronics After-Sales CRM.

## Architecture
- **Roles:** `ADMIN`, `BRANCH_MANAGER`, `TECHNICIAN`, `CUSTOMER`
- **Modules:** `auth`, `branch`, `customer`, `complaint`, `technician`, `config`, `exception`
- **Automatic Assignment Engine:**
  1. Customer submits a complaint with GPS coordinates -> routed to nearest active branch with an enabled `BRANCH_MANAGER`.
  2. `TechnicianAssignmentService` selects the nearest eligible technician (enabled, same branch, active duty session, fresh GPS within `120s`, no active complaint, no pending offer) and creates a `PENDING` offer with a 5-minute deadline.
  3. `TechnicianAssignmentScheduler` expires overdue offers every 30 seconds and retries the next eligible technician.
  4. If no eligible technician remains, the complaint stays unassigned in `GET /api/manager/complaints/unassigned` for manual assignment or reassignment.

## Key API Endpoints
- **Auth:** `/api/auth/register`, `/api/auth/login`, `/api/auth/change-password`, `/api/auth/forgot-password`, `/api/auth/verify-otp`, `/api/auth/reset-password`, `/api/auth/logout`
- **Customer Portal:**
  - `GET /api/customer-portal/profile`, `PUT /api/customer-portal/profile`
  - `GET /api/customer-portal/products`, `POST /api/customer-portal/products`
  - `GET /api/customer-portal/repairs`
  - `POST /api/customer-portal/complaints`, `GET /api/customer-portal/complaints`, `POST /api/customer-portal/complaints/{id}/reopen`, `POST /api/customer-portal/complaints/{id}/appeal`, `POST /api/customer-portal/complaints/{id}/close`, `GET /api/customer-portal/complaints/{id}/history`
  - `POST /api/customer-portal/complaints/{id}/feedback`, `GET /api/customer-portal/feedback`
- **Manager Complaints:**
  - `GET /api/manager/complaints?page=0&size=20`
  - `GET /api/manager/complaints/unassigned?page=0&size=20`
  - `GET /api/manager/complaints/{complaintId}/offers`
  - `GET /api/manager/complaints/{complaintId}/history`
  - `POST /api/manager/complaints/{complaintId}/assign-technician`
  - `POST /api/manager/complaints/{complaintId}/reassign`
  - `POST /api/manager/complaints/{complaintId}/review`, `.../appeal/accept`, `.../appeal/reject`, `.../close`
- **Technician Duty, Location, Assignments & Repairs:**
  - `POST /api/technicians/duty/start`, `POST /api/technicians/duty/end`, `GET /api/technicians/duty/status`
  - `POST /api/technicians/location/update`, `GET /api/technicians/location/{technicianId}`, `GET /api/technicians/location/{technicianId}/history`
  - `GET /api/technicians/assignments/pending`, `GET /api/technicians/assignments/history`, `POST /api/technicians/assignments/{id}/accept`, `POST /api/technicians/assignments/{id}/reject`
  - `GET /api/technicians/complaints/assigned`, `POST /api/technicians/complaints/{id}/start`, `POST /api/technicians/complaints/{id}/notes`, `POST /api/technicians/complaints/{id}/resolve`, `POST /api/technicians/complaints/{id}/repair-records`, `GET /api/technicians/complaints/{id}/repair-records`
- **Admin Reports & Management:**
  - `GET /api/admin/reports/summary`
  - `/api/branches/**`, `/api/branches/managers/**`, `/api/technicians/**`, `/api/customers/**`
- **Docs & Health:**
  - Swagger UI: `/swagger-ui.html` (OpenAPI JSON: `/v3/api-docs`)
  - Health: `/actuator/health`
  - Request Tracing: `X-Request-Id` header propagated via MDC

## Environment Variables
- `DB_URL` (default `jdbc:mysql://localhost:3306/crm`)
- `DB_USERNAME` / `DB_PASSWORD`
- `JWT_SECRET` (required in `prod` profile; Base64-encoded >=256-bit key)
- `CORS_ALLOWED_ORIGINS` (default `http://localhost:5173,http://localhost:3000`)
- `ADMIN_BOOTSTRAP_ENABLED`, `ADMIN_NAME`, `ADMIN_USERNAME`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`

## Build, Test & Production Run
```bash
mvn clean test
mvn clean package -DskipTests
java -jar target/CRM-1.0-SNAPSHOT.jar --spring.profiles.active=prod
```
