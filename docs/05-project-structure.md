# 05 — Project Structure

## Backend Repository (`/Users/mac/IdeaProjects/CRM`)
```text
CRM/
├── pom.xml
├── README.md
├── docs/                                  # System & API documentation
├── src/
│   ├── main/
│   │   ├── java/com/rahim/crm/
│   │   │   ├── CrmApplication.java        # @SpringBootApplication, @EnableScheduling
│   │   │   ├── Security/                  # JwtService, JwtAuthenticationFilter, FirstLoginPasswordChangeFilter, CustomUserDetailsService, CustomUserPrincipal
│   │   │   ├── auth/                      # AuthController, AuthService, UserRepository, PasswordResetOtpRepository
│   │   │   ├── branch/                    # Branch entity, repo, service, controller, DTOs
│   │   │   ├── complaint/                 # Complaint, ComplaintHistory, enums, repo, service, Customer & Manager controllers
│   │   │   ├── config/                    # SecurityConfig, OpenApiConfig, AdminBootstrapConfig, RequestCorrelationFilter
│   │   │   ├── controller/                # AdminReportController, ProtectedController, RoleTestController
│   │   │   ├── customer/                  # Customer, RegisteredProduct, repos, CustomerService, CustomerPortalService, controllers
│   │   │   ├── dto/                       # Shared Auth, ApiResponse, ErrorResponse, AdminDashboardSummaryResponse DTOs
│   │   │   ├── entity/                    # User, Role, PasswordResetOtp
│   │   │   ├── exception/                 # GlobalExceptionHandler
│   │   │   ├── manager/                   # BranchManagerController, BranchManagerService, manager DTOs
│   │   │   ├── repair/                    # RepairRecord, RepairPartUsage, RepairStatus, RepairPartAction, repos, DTOs
│   │   │   ├── service/                   # AdminReportService
│   │   │   └── technician/                # Technician profile, duty, location, assignment, scoring, eligibility, feedback, scheduler
│   │   └── resources/
│   │       ├── application.properties
│   │       └── application-prod.properties
│   └── test/java/com/rahim/crm/           # 13 JUnit 5 / Mockito / @WebMvcTest suites
```

## Frontend Repository (`/Users/mac/IdeaProjects/crm-frontend`)
```text
crm-frontend/
├── package.json
├── src/
│   ├── App.jsx                            # BrowserRouter and role-protected routes
│   ├── api/                               # axiosClient.ts, authApi.ts, adminApi.js, managerApi.js, technicianApi.js, customerApi.js, branchesApi.ts, managersApi.ts
│   ├── components/
│   │   ├── common/                        # Alert, Badge, Button, Card, ConfirmDialog, EmptyState, LocationPickerMap, Modal, Pagination, Spinner
│   │   ├── layout/                        # AppLayout, Navbar, ProtectedRoute, Sidebar
│   │   ├── technician/                    # ActiveComplaintCard, AssignmentCountdown, AssignmentOfferCard, TechnicianDutyStatus
│   │   └── tracking/                      # TechnicianTrackingMap, LocationHistoryModal
│   ├── context/                           # AuthContext.tsx
│   ├── pages/                             # auth/, admin/, manager/, technician/, customer/, HomePage, NotAuthorizedPage, NotFoundPage
│   ├── types/                             # api.types.ts, auth.types.ts, branch.types.ts, manager.types.ts
│   └── utils/                             # authUtils.ts, geolocation.ts
```
