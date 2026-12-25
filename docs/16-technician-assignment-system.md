# 16 — Technician Assignment System

## Assignment Flow Diagram
```mermaid
flowchart TD
    A["Customer files complaint with GPS"] --> B["ComplaintService: Haversine nearest active branch + enabled manager"]
    B -->|None found| C["409 Conflict: No active branch with enabled manager"]
    B -->|Branch & manager set| D["TechnicianEligibilityService: filter branch technicians"]
    D --> E["Exclude disabled, attempted, busy, pending, off-duty, stale GPS > 120s"]
    E -->|No eligible candidates| F["Remains unassigned in Manager Queue"]
    E -->|Candidates found| G["TechnicianScoringService: 80% distance + 15% workload + 5% fairness"]
    G --> H["TechnicianAssignmentService: lock complaint & best candidate"]
    H --> I["Create PENDING offer (5-minute deadline)"]
    I -->|ACCEPTED| J["Assign technician to complaint"]
    I -->|REJECTED or EXPIRED| K["Mark offer REJECTED / EXPIRED"]
    K --> D
```

Source diagram: [technician-assignment-flow.mmd](diagrams/technician-assignment-flow.mmd).

## Eligibility & Bulk Querying (`TechnicianEligibilityService`)
Candidates are filtered from `userRepository.findAllByBranch_IdAndRole(branchId, Role.TECHNICIAN)` using bulk `IN` queries (no N+1 loop):
- Must have `enabled == true`.
- Excluded if already attempted in the **current assignment cycle** (since the latest `COMPLAINT_REOPENED` or `APPEAL_ACCEPTED` history event).
- Excluded if they have an active complaint (`status NOT IN (RESOLVED, CLOSED)`).
- Excluded if they have another `PENDING` assignment offer.
- Must have an `ACTIVE` `TechnicianDutySession`.
- Must have a valid GPS fix recorded within `120` seconds (`TechnicianLocationService.STALE_THRESHOLD_SECONDS`).

## Weighted Scoring (`TechnicianScoringService`)
- `distanceScore = max(0.0, 1.0 - (distanceKm / maxDistance))` (`1.0` if `maxDistance <= 0`).
- `workloadScore = 1.0 / (1.0 + recentWorkload)` (accepted offers in last 24h).
- `fairnessScore = 1.0 / (1.0 + weeklyAssignments)` (accepted offers in last 7 days).
- `score = (0.80 * distanceScore) + (0.15 * workloadScore) + (0.05 * fairnessScore)`.

## Locking, Expiration & Manager Fallback (`TechnicianAssignmentService`, `TechnicianAssignmentScheduler`)
- **Pessimistic Locking:** `createAssignmentOffer`, `acceptAssignment`, `rejectAssignment`, and `expireAssignment` lock the `Complaint`, `TechnicianAssignment`, `User`, and `TechnicianDutySession` rows (`findByIdForUpdate`, `findActiveSessionForUpdate`).
- **5-Minute Deadline & Retry:** `TechnicianAssignmentScheduler.expireOverdueAssignments()` runs every `30,000 ms`, expires overdue `PENDING` offers, logs `TECHNICIAN_ASSIGNMENT_EXPIRED`, and calls `createAssignmentOffer()` for the next candidate.
- **Manager Fallback:** When no eligible candidate remains, the complaint stays unassigned in `GET /api/manager/complaints/unassigned`. The branch manager can trigger `POST /api/manager/complaints/{id}/auto-assign` or manually assign/reassign (`assign-technician` / `reassign`), which cancels any `PENDING` auto-offer first. The system never falls back to a second-nearest branch.
