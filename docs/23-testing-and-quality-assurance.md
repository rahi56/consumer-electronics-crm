# 23 — Testing & Quality Assurance

## Executed Automated Tests (Verified)
Running `mvn test` in `/Users/mac/IdeaProjects/CRM` executes **61 tests** across **13 test classes** using JUnit 5, Mockito, and `@WebMvcTest`:

| Test Class | Count | Scope Covered |
|---|---|---|
| `ComplaintServiceTest` | 12 | Nearest branch routing, invalid coords/no manager guards, manual/unassigned queue, start/resolve, appeal accept/reject, customer close. |
| `TechnicianAssignmentServiceTest` | 8 | Offer creation, accept/reject/expire, overdue deadline handling, duplicate assignment prevention. |
| `TechnicianLocationControllerTest` | 7 | `@WebMvcTest` + `SecurityConfig` role matrix for `/location/all`, `/location/update`, `/location/{id}/history`. |
| `SecurityAuthorizationTest` | 6 | `@WebMvcTest` role matrix across `ADMIN`, `BRANCH_MANAGER`, `TECHNICIAN`, `CUSTOMER`. |
| `CustomerPortalServiceTest` | 6 | Product registration, duplicate serial `409`, warranty status, profile update, repair history. |
| `TechnicianDutyServiceTest` | 5 | Start duty + initial GPS seed, duplicate duty guard, end duty pending-offer & active-complaint guards. |
| `TechnicianLocationServiceTest` | 5 | `ADMIN` cross-branch, `BRANCH_MANAGER` branch-scoped `/all`, `TECHNICIAN` denied, cross-branch `403`, GPS update. |
| `TechnicianFeedbackControllerTest` | 4 | Submit feedback (`201`), rating validation (`400`), role checks. |
| `TechnicianEligibilityServiceTest` | 2 | Disabled/attempted/busy/pending/off-duty/stale-GPS filtering, weighted ranking, reopen cycle. |
| `TechnicianFeedbackServiceTest` | 2 | Feedback creation & duplicate `409` guard. |
| `TechnicianServiceTest` | 2 | Manager-scoped technician creation (`TECH-%06d`, `User` fields), duplicate email `409`. |
| `TechnicianScoringServiceTest` | 1 | `80%` distance, `15%` workload, `5%` fairness calculation. |
| `AdminReportServiceTest` | 1 | Dashboard metric aggregation. |

## Frontend Build Verification
- `npm run build` (`vite build`) verified in `crm-frontend`. No automated frontend unit/E2E tests (Jest/Vitest/Playwright) exist yet.

## Recommended Additional Tests
- MySQL integration tests (`@SpringBootTest` / Testcontainers) verifying pessimistic locking under concurrent threads.
- End-to-end Playwright tests for live tracking map, duty toggle, and complaint submission.
