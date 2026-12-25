# 17 — Technician Duty & GPS Tracking

## Duty Session Lifecycle (`TechnicianDutyService`)
- **Start Duty (`POST /api/technicians/duty/start`):** Acquires pessimistic lock (`findActiveSessionForUpdate`), prevents duplicate `ACTIVE` sessions, creates `TechnicianDutySession` with `startLatitude`/`startLongitude`, and seeds an initial `TechnicianLocation` record so the technician is immediately eligible for distance-based auto-assignment.
- **End Duty (`POST /api/technicians/duty/end`):** Enforces two strict guards before marking `ENDED`:
  1. Cannot end duty while a `PENDING` `TechnicianAssignment` exists.
  2. Cannot end duty while an active complaint (`status NOT IN (RESOLVED, CLOSED)`) is assigned.

## GPS Updates & Staleness (`TechnicianLocationService`)
- **Write Throttling (`THROTTLE_SECONDS = 20`):** `POST /api/technicians/location/update` silently ignores updates received less than 20 seconds after the previous fix in the same duty session.
- **Stale Threshold (`STALE_THRESHOLD_SECONDS = 120`):** `toResponse()` computes `locationAgeSeconds` and sets `stale = ageSeconds > 120`.
- **Role & Branch Scoping:**
  - `ADMIN` retrieves active-duty technicians across all branches (`findAllByRoleAndEnabledTrue`).
  - `BRANCH_MANAGER` retrieves only active-duty technicians in their own branch (`findAllByBranch_IdAndRole`). Cross-branch `/{technicianId}` or `/{technicianId}/history` requests throw `AccessDeniedException` (`403`).
- **Frontend Map:** `TechnicianTrackingMap.tsx` renders Leaflet markers (blue pin = fresh `<= 120s`, amber dot = stale `> 120s`), fits bounds on load/filter changes, and `AdminLiveTrackingPage` / `ManagerLiveTrackingPage` poll `/api/technicians/location/all` every `20,000 ms`.
