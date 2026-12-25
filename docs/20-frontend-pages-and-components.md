# 20 — Frontend Pages & Components

## Pages by Role (`src/App.jsx`)

| Role | Route | Page Component | Primary Backend APIs Used |
|---|---|---|---|
| Public | `/`, `/login`, `/register`, `/forgot-password` | `HomePage`, `LoginPage`, `RegisterPage`, `ForgotPasswordPage` | `/api/auth/login`, `/register`, `/forgot-password`, `/verify-otp`, `/reset-password` |
| Auth | `/change-password` | `ChangePasswordPage` | `POST /api/auth/change-password` |
| `CUSTOMER` | `/customer/dashboard`, `/complaints/new`, `/complaints`, `/products`, `/repairs`, `/profile` | `CustomerDashboard`, `NewComplaintPage`, `MyComplaintsPage`, `RegisteredProductsPage`, `RepairHistoryPage`, `CustomerProfilePage` | `/api/customer-portal/**` |
| `TECHNICIAN` | `/technician/dashboard`, `/assignments`, `/complaints`, `/feedback` | `TechnicianDashboard`, `TechnicianAssignmentsPage`, `TechnicianComplaintsPage`, `TechnicianFeedbackPage` | `/api/technicians/duty/**`, `/location/update`, `/assignments/**`, `/complaints/**`, `/feedback` |
| `BRANCH_MANAGER` | `/manager/dashboard`, `/complaints`, `/technicians`, `/technicians/live-location`, `/customers` | `ManagerDashboard`, `ManagerComplaintsPage`, `ManagerTechniciansPage`, `ManagerLiveTrackingPage`, `ManagerCustomersPage` | `/api/manager/complaints/**`, `/api/technicians/**`, `/api/technicians/location/**`, `/api/customers/**` |
| `ADMIN` | `/admin/dashboard`, `/branches`, `/managers`, `/technicians`, `/technicians/live-location`, `/customers`, `/complaints` | `AdminDashboard`, `AdminBranchesPage`, `AdminManagersPage`, `AdminTechniciansPage`, `AdminLiveTrackingPage`, `AdminCustomersPage`, `AdminComplaintsPage` | `/api/admin/reports/summary`, `/api/branches/**`, `/api/technicians/**`, `/api/customers/**` |

## Key Reusable Components
- **Maps & GPS (`src/components/tracking/`, `src/components/common/LocationPickerMap.tsx`, `src/utils/geolocation.ts`):**
  - `LocationPickerMap`: Leaflet map for selecting branch/complaint coordinates.
  - `TechnicianTrackingMap`: Displays fresh (`<= 120s`) and stale (`> 120s`) markers, popups with branch, duty status, and update timestamp, auto-fitting bounds on load/filter change.
  - `LocationHistoryModal`: Paginated duty-session GPS history viewer.
  - `getBrowserLocation()`: Browser Geolocation API wrapper with high-accuracy attempt and Wi-Fi/network fallback.
- **Technician Operations (`src/components/technician/`):** `TechnicianDutyStatus`, `AssignmentOfferCard`, `AssignmentCountdown` (live 5-minute countdown), `ActiveComplaintCard`.
- **Common UI (`src/components/common/`):** `Alert`, `Badge`, `Button`, `Card`, `ConfirmDialog`, `EmptyState`, `Modal`, `Pagination`, `Spinner`.
