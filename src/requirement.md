I Coding Agent Brief --- Consumer Electronics After-Sales CRM Frontend
Your mission
Implement the frontend for the existing Consumer Electronics
After-Sales CRM. Work directly in the existing frontend repository,
preserve working code, and integrate with the existing Spring Boot
backend.

You are an implementation agent, not a greenfield architect. Inspect the
repositories and backend API before writing code. Do not invent
endpoints, request fields, response fields, roles, or workflow rules.
1. Project context
   Application
- Product: Consumer Electronics After-Sales CRM
- Architecture: modular-monolith backend with a separate web frontend
- Backend: Java 21, Spring Boot 3.5.x, Spring Security, Spring Data
  JPA, Hibernate
- Database: MySQL
- API: REST/JSON
- Authentication: JWT access token; BCrypt password hashing
- Frontend: React + TypeScript + Vite
- Backend local URL: http://localhost:8080
- Frontend local URL: http://localhost:5173
- Backend base API prefix: /api
  Local repository locations
- Backend: /Users/mac/IdeaProjects/CRM
- Frontend: /Users/mac/IdeaProjects/crm-frontend
  Use the existing frontend repository. Do not create a second frontend
  project.
  Product vision
  The application supports a consumer-electronics company operating
  through multiple service branches. Customers register products and
  submit service complaints. Branch managers coordinate branch operations
  and technicians. Technicians receive assignments and perform repair
  work. Administrators manage the company-wide system.

The frontend must be role-aware, usable, responsive, and consistent.
Backend authorization is authoritative; frontend route guards are only a
user-experience layer.
2. Critical instructions for the coding agent
1. Inspect before changing. Start by inspecting the frontend tree,
   package.json, existing routes, components, styles, API utilities,
   authentication state, and current screens.
2. Inspect backend controllers, DTOs, security configuration, and
   Swagger/OpenAPI documentation to establish the actual API contract.
3. Do not assume that this blueprint's suggested endpoints are
   implemented. Use exact routes and JSON fields from the backend
   source or OpenAPI.
4. Do not rewrite the application from scratch or delete working files
   without a clear reason.
5. Preserve existing working login/authentication logic where possible.
   Fix it rather than replacing it blindly.
6. Use TypeScript. Avoid any; define API request/response types based
   on actual backend DTOs.
7. Keep API calls in a centralized API layer. Do not scatter raw
   fetch calls throughout page components.
8. Keep authentication and role checks centralized.
9. Never put passwords, OTPs, JWTs, or secrets in source code or logs.
10. Do not store a JWT in an insecure or unnecessarily persistent
    location. Inspect the current backend token model and existing
    frontend approach; document the chosen storage trade-off. Do not
    silently migrate token storage.
11. Do not trust a branchId, customerId, or technicianId selected
    in the browser as authorization. The backend must enforce ownership
    and scope.
12. Do not add AI/ML functionality, microservices, real-time chat, or
    unrelated features.
13. Do not introduce Lombok or change backend code unless explicitly
    asked.
14. Work in small, verifiable increments. After each meaningful stage,
    run the available lint/typecheck/build commands and report the
    result.
15. Never claim a feature works unless you have run it or the user has
    verified it.
16. If an API contract or business rule is unclear, stop and report the
    exact ambiguity instead of guessing.
17. Do not expose database IDs, password hashes, internal entity fields,
    or backend exception details unnecessarily in the UI.
18. Do not use mock data as if it were live data. If temporary mock data
    is required for layout development, label it clearly and remove it
    before declaring the feature integrated.
3. Current verified backend capabilities and authorization
   The following have been implemented and recently tested. Treat them as
   current known facts, but verify exact DTOs and routes from backend
   source before integration.
   Roles
   Exactly four roles:
- ADMIN
- BRANCH_MANAGER
- TECHNICIAN
- CUSTOMER
  Technician account management
  Recently verified through Postman:
- Admin can list technicians by branch across branches.
- A branch manager can list technicians only in their own branch.
- A manager cannot view another branch's technicians.
- Admin can create a technician and choose an active branch using
  branchId.
- A branch manager can create a technician in their own branch; the
  server derives the branch from the authenticated manager. The
  manager's request does not need branchId.
- A manager cannot update, activate, deactivate, or reassign
  technician accounts; these requests returned 403.
- Technician creation returns a generated technician ID and
  temporary-password-related response. Inspect the response DTO and do
  not display sensitive credentials longer than the intended one-time
  workflow.
  Known controller family includes: - TechnicianController -
  TechnicianDutyController - TechnicianFeedbackController -
  TechnicianAssignmentController - TechnicianLocationController -
  TechnicianComplaintController

The technician assignment controller currently exposes these routes
(verify exact behavior in source): -
GET /api/technicians/assignments/pending -
GET /api/technicians/assignments/history -
POST /api/technicians/assignments/{assignmentId}/accept -
POST /api/technicians/assignments/{assignmentId}/reject

The pending and history endpoints were tested using a technician token
and returned 200 OK with [] when there were no records.
Branch manager management
The backend supports manager management, unassigned managers, and branch
assignment/release workflows. Inspect BranchManagerController,
BranchManagerService, DTOs, and SecurityConfig before building these
screens.

Important business rules: - One enabled manager per branch is the
intended rule. - An enabled manager with branchId = null is an
unassigned manager. - A disabled manager is not the same as an
unassigned manager. - Only Admin can manage manager-to-branch
assignment. - Do not assume manager transfer semantics; follow the
service implementation and API responses.
Complaint and customer portal work
The backend has complaint and customer-portal functionality. Prior
project work includes: - Customer profile and portal features -
Product/repair/complaint views - Complaint creation, status/history,
reopen/appeal/close operations - Manager complaint queue and
assignment/review operations - Technician complaint/repair workflow -
Technician duty and location tracking - Admin reports/dashboard

These are project-context indicators, not a guarantee that every listed
action is currently complete or that routes match suggested names.
Inspect the actual source and verify the API contract.
4. First task: frontend reconnaissance
   Before implementation, produce a concise inventory:
   Frontend inspection
- List the current frontend folder structure.
- Identify entry point, router, layouts, pages, reusable components,
  styles, and API utilities.
- Inspect dependencies and available scripts in package.json.
- Identify existing login flow, token storage, auth context/provider,
  route guards, and role handling.
- Identify current build errors, lint errors, and TypeScript errors.
  Backend inspection
  Inspect at least: - SecurityConfig - AuthController and auth DTOs -
  BranchController - BranchManagerController and manager DTOs -
  TechnicianController and technician DTOs -
  TechnicianDutyController - TechnicianLocationController -
  TechnicianAssignmentController - TechnicianComplaintController -
  ManagerComplaintController - ComplaintController -
  CustomerPortalController - CustomerController - Any product, repair,
  feedback, report, or dashboard controllers that exist

Also inspect the global API response/error format and Swagger/OpenAPI
configuration.
Reconnaissance output
Before large changes, report: 1. Existing frontend structure and what
can be reused. 2. Actual login request/response shape. 3. How the
backend expects the JWT to be sent. 4. Actual endpoints grouped by role
and module. 5. Any API gaps or ambiguous contracts. 6. Current
build/typecheck status. 7. A short, dependency-ordered implementation
plan.

Do not start by generating every page at once.
5. Frontend architecture requirements
   Use a maintainable structure suited to the existing project. Adapt to
   existing conventions rather than forcing a new structure.

Suggested organization:
src/
app/
App.tsx
router.tsx
providers/
api/
http.ts
auth.api.ts
branches.api.ts
managers.api.ts
technicians.api.ts
assignments.api.ts
complaints.api.ts
customers.api.ts
products.api.ts
reports.api.ts
auth/
AuthProvider.tsx
ProtectedRoute.tsx
rolePermissions.ts
components/
layout/
navigation/
feedback/
forms/
tables/
status/
features/
auth/
admin/
branches/
managers/
technicians/
customers/
complaints/
assignments/
repairs/
reports/
hooks/
types/
utils/
styles/
This is a suggestion, not a requirement to restructure a working app.
API client
Create or improve one centralized HTTP client that: - Uses a
configurable base URL, e.g. VITE_API_BASE_URL=http://localhost:8080. -
Adds Authorization: Bearer <token> to protected requests. - Sets JSON
headers appropriately. - Handles empty responses and non-JSON responses
safely. - Handles 401, 403, validation 400, 404, 409, and
500 consistently. - Does not display raw stack traces or internal
exception details. - Supports request cancellation where useful. -
Avoids logging credentials, tokens, OTPs, or personal data.

Use environment variables for configuration. Add .env.example with
placeholders only. Never commit a real .env.
Authentication
Implement based on actual backend contracts: - Login using the exact
supported identifier (email/username) and password fields. - Parse the
actual login response and token field. - Store the token using the
agreed storage strategy. - Restore authentication state after refresh
according to that strategy. - Load the authenticated user's role and
profile from a supported endpoint or login response. - Support logout
and clear local auth state. - Handle expired/invalid token (401)
gracefully. - Respect mustChangePassword if the backend returns it;
users who must change their password should be routed to the
password-change flow before accessing normal pages. - Do not assume the
backend has refresh tokens. - Do not put secrets in URL query
parameters.
Route protection
Create: - An authenticated route guard. - Role-based route guards. - A
not-authorized page. - A not-found page. - A sensible loading state
while auth is being restored.

Role-based navigation must not be treated as backend security. A user
who manually enters a URL must still be blocked by the frontend, and the
backend must remain authoritative.
6. Role-based application areas
   Build navigation and dashboards for the four roles. Show only actions
   relevant to the current role.
   ADMIN
   Admin needs company-wide visibility and management screens for: -
   Dashboard and reports - Branches - Branch managers, including unassigned
   manager pool - Technicians across branches - Customers - Product catalog
   and service configuration where backend APIs exist - Complaints and
   service operations where backend APIs exist

Admin-specific technician UI: - List technicians by selected branch. -
Select an active branch when creating a technician. - Show technician ID
and account status. - Do not offer manager-only branch restrictions to
Admin. - Update, activate, deactivate, and reassign only if the backend
exposes and authorizes those operations.
BRANCH_MANAGER
Manager operates only within the manager's assigned branch.

Manager screens: - Branch dashboard - Branch complaints and unassigned
queue - Branch technicians - Technician assignment/offer monitoring -
Customer/service records within permitted branch scope -
Duty/availability/location information where supported - Complaint
progress and service reviews where supported

Manager-specific technician UI: - Fetch only the manager's own branch
technicians using the actual API. - Create technician without a branch
selector; the backend derives the manager's branch. - Do not show
update, activate, deactivate, or reassign actions because these are
Admin-only. - Handle unassigned manager accounts (no branch) by showing
a clear "No branch assigned" state and preventing access to branch
operational screens. Confirm the backend's actual behavior and do not
invent a branch.
TECHNICIAN
Technician screens: - Personal dashboard - Duty start/end controls -
Location update/status where supported - Pending assignment offers -
Assignment history - Assigned complaints/jobs - Complaint/repair details
and progress updates - Diagnosis, notes, repair completion and feedback
workflows only where backend APIs support them

Assignment UX: - Show pending offers from
GET /api/technicians/assignments/pending. - Allow accept/reject using
the exact assignment ID and actual endpoints. - Show history from
GET /api/technicians/assignments/history. - Refresh or invalidate
relevant data after accept/reject. - Display empty states when no
pending offers or history exist. - Prevent duplicate submissions while
an action is in progress. - Show meaningful validation and conflict
errors.
CUSTOMER
Customer screens: - Personal dashboard - Profile - Registered products -
Complaint creation and tracking - Complaint timeline/history -
Repair/service history - Appointment features if supported -
Feedback/rating if supported - Reopen/appeal/close actions only when the
backend permits them

Customer UI must never allow a customer to select another customer's ID
or view another customer's records.
7. UI and UX requirements
- Build a professional, clean CRM interface appropriate for desktop
  and tablet, with usable mobile layouts.
- Use a consistent design system: spacing, typography, colors,
  buttons, inputs, tables, cards, dialogs, badges, and status
  indicators.
- Provide loading, empty, success, validation-error, permission-error,
  and server-error states.
- Use confirmation dialogs for destructive or irreversible actions.
- Use accessible labels, keyboard navigation, focus states, and
  semantic HTML.
- Use tables for management lists with search/filter/pagination only
  when supported by the backend or safely implemented client-side for
  small result sets.
- Avoid fetching huge unpaginated collections if the backend supports
  pagination.
- Do not invent status labels. Map actual enum values to
  human-readable labels and styles.
- Use date/time formatting consistently and account for the backend's
  timestamp format.
- Do not display null, undefined, raw enum codes, or Java
  exception names to end users.
- Keep forms validated on the client for usability, but backend
  validation remains authoritative.
- Preserve user-entered form data when a request fails where
  practical.
8. Implementation order
   Follow this order. Do not skip ahead to later modules before the
   foundation works.
   Stage 0 --- Stabilize frontend foundation
- [ ] Inspect existing project and baseline scripts.
- [ ] Confirm frontend starts.
- [ ] Confirm frontend builds.
- [ ] Configure API base URL.
- [ ] Implement/repair centralized API client.
- [ ] Implement authentication provider and token handling.
- [ ] Implement logout and expired-token behavior.
- [ ] Implement role-aware route protection.
- [ ] Implement app shell, responsive sidebar/header, loading, error,
  and not-found states.
  Acceptance criteria - App starts and builds. - Login works against
  the real backend. - Protected route works after login and refresh. -
  Invalid/expired token returns user to login cleanly. - A role cannot
  open another role's frontend route. - Backend remains the final
  authorization authority.
  Stage 1 --- Admin and branch manager foundation
- [ ] Admin dashboard shell.
- [ ] Branch list and branch detail, if APIs exist.
- [ ] Branch manager list/create/update/activate/deactivate as
  supported.
- [ ] Unassigned manager list and assign/unassign flows as supported.
- [ ] Display branch assignment status correctly.
- [ ] Manager branch dashboard shell.
- [ ] Manager with no assigned branch sees a clear restricted state.
  Acceptance criteria - Admin sees company-wide branch/manager data. -
  Manager only sees permitted branch data. - Branch assignment UI follows
  backend validation and conflicts. - No duplicate manager assignment is
  silently accepted.
  Stage 2 --- Technician management
- [ ] Admin technician list by branch.
- [ ] Manager technician list for own branch.
- [ ] Admin technician creation with active branch selection.
- [ ] Manager technician creation without branch selection.
- [ ] Technician detail view.
- [ ] Admin-only edit/activate/deactivate/reassign controls, only if
  supported.
- [ ] Clear empty/loading/error states.
  Acceptance criteria - Admin can view technicians in multiple
  branches. - Manager cannot browse another branch. - Manager creation
  always uses the authenticated manager's branch. - Manager UI does not
  show Admin-only account-management actions. - UI behavior matches the
  verified backend permissions.
  Stage 3 --- Technician operations
- [ ] Duty start/end.
- [ ] Location update/status.
- [ ] Pending assignment offers.
- [ ] Assignment history.
- [ ] Accept/reject assignment.
- [ ] Assigned complaint/job list.
- [ ] Repair/complaint detail and progress actions supported by
  backend.
  Acceptance criteria - Technician only sees their own operational
  data. - Empty pending/history lists render correctly. - Accept/reject
  actions show the result and refresh data. - Conflicts and expired offers
  are handled gracefully.
  Stage 4 --- Customer and complaint experience
- [ ] Customer dashboard and profile.
- [ ] Registered products and product details.
- [ ] Complaint creation.
- [ ] Complaint list, detail, timeline/history.
- [ ] Reopen/appeal/close actions according to backend rules.
- [ ] Repair history.
- [ ] Feedback/rating where supported.
  Acceptance criteria - Customer only sees their own records. -
  Complaint form sends the exact DTO expected by backend. - Status
  timeline reflects backend data, not locally invented state. - Invalid
  transitions are shown as clear messages.
  Stage 5 --- Manager complaint and assignment workflow
- [ ] Branch complaint queue.
- [ ] Unassigned complaint queue.
- [ ] Complaint detail/review.
- [ ] Assign/reassign technician where supported.
- [ ] Appointment actions where supported.
- [ ] Technician progress monitoring.
- [ ] Branch-scoped customer/technician information.
  Acceptance criteria - Manager cannot access another branch's
  complaint. - Only same-branch eligible technicians can be assigned,
  according to backend rules. - Assignment offer and status are refreshed
  from backend. - The UI does not claim assignment succeeded until the
  server confirms it.
  Stage 6 --- Admin reporting and remaining modules
- [ ] Admin dashboard metrics from actual report APIs.
- [ ] Reports and filters supported by backend.
- [ ] Product catalog/warranty screens only when APIs exist.
- [ ] Inventory, payment, dispute, notification, audit screens only
  when their backend modules exist and are ready.
- [ ] Do not build fake integrations or nonfunctional buttons.
  Stage 7 --- Final quality pass
- [ ] Responsive layout and accessibility review.
- [ ] TypeScript strictness and lint review.
- [ ] Build and run checks.
- [ ] Verify all role navigation and direct URL access.
- [ ] Verify 401/403/400/404/409 error handling.
- [ ] Verify no secrets or sensitive data in logs or source.
- [ ] Document setup, environment variables, and implemented pages.
- [ ] Report known gaps and backend dependencies.
9. Backend integration checklist
   For each screen/action: 1. Identify the exact controller mapping. 2.
   Identify the request DTO and validation constraints. 3. Identify the
   response DTO or response wrapper. 4. Identify required role and
   service-layer scope. 5. Identify success and error status codes. 6.
   Implement typed API function. 7. Implement UI state and form. 8. Test
   success and failure. 9. Confirm the backend data is reflected in the UI.

Never infer the API from a suggested endpoint list in a planning
document. The actual controller and DTO source wins.
10. Error handling expectations
    Present user-friendly messages for: - 400: invalid form fields or
    request - 401: session expired or authentication required - 403:
    insufficient permission - 404: record not found or unavailable -
    409: duplicate or conflicting operation - 422: business-rule
    validation if used by backend - 500: generic server error with a retry
    suggestion

If the backend returns a structured field-error map, display the
relevant message beside the field. Do not show stack traces, SQL
messages, token data, or raw internal exception details.
11. Environment and commands
    Inspect existing scripts first. Do not assume script names without
    checking package.json.

Expected local configuration may look like:
VITE_API_BASE_URL=http://localhost:8080
Add only placeholder configuration to .env.example.

Common commands may include:
npm install
npm run dev
npm run build
npm run lint
Run only scripts that actually exist in the project's package.json.
12. Definition of done
    A frontend feature is done only when: - It uses the real backend API
    contract. - It has typed request and response models. - It has loading,
    empty, success, and error states. - It respects role-aware navigation. -
    It does not rely on frontend-only authorization. - It handles backend
    validation and conflict responses. - It works at desktop and mobile
    widths. - It passes the available lint/typecheck/build checks. - It has
    been tested against the running backend or its unavailability is clearly
    reported. - No fake success state or misleading mock data remains. -
    Documentation is updated.
13. Required working style and progress reports
    Work incrementally and report after each stage.

For every stage, provide: 1. Files inspected. 2. Files created or
changed. 3. What was implemented. 4. Exact commands run. 5. Actual
command results. 6. Manual test steps and results. 7. Remaining issues
or backend dependencies. 8. The next smallest task.

Do not make a large batch of speculative changes. Start with
reconnaissance and Stage 0. Wait for confirmation if a business rule or
API contract is unclear.
14. Immediate instruction
    Begin now with Stage 0 reconnaissance.

First inspect the existing frontend repository and backend
controller/DTO/security source. Do not start building screens until you
have documented the real API contract and current frontend state. Then
propose the smallest safe implementation step and execute it.