# 13 — Complaint Management

## Complaint Lifecycle Diagram
```mermaid
stateDiagram-v2
    [*] --> OPEN : "Customer submits complaint"
    OPEN --> UNDER_REVIEW : "Manager reviews"
    OPEN --> IN_PROGRESS : "Technician starts work"
    UNDER_REVIEW --> IN_PROGRESS : "Technician starts work"
    IN_PROGRESS --> RESOLVED : "Technician resolves"
    RESOLVED --> CLOSED : "Customer or Manager closes"
    RESOLVED --> REOPENED : "Customer reopens"
    CLOSED --> REOPENED : "Customer reopens"
    RESOLVED --> APPEALED : "Customer appeals"
    CLOSED --> APPEALED : "Customer appeals"
    APPEALED --> REOPENED : "Manager accepts appeal"
    APPEALED --> CLOSED : "Manager rejects appeal"
    REOPENED --> UNDER_REVIEW : "Manager reviews"
    REOPENED --> IN_PROGRESS : "Technician starts work"
```

Source diagram: [complaint-lifecycle.mmd](diagrams/complaint-lifecycle.mmd).

## Key Rules (`ComplaintService`)
- **Creation & Nearest Branch Routing:** `createComplaint()` validates service GPS (`latitude` `[-90, 90]`, `longitude` `[-180, 180]`), iterates `branchRepository.findByActiveTrue()`, skips branches without valid coordinates or an enabled `BRANCH_MANAGER`, selects the closest branch via Haversine distance, sets `branch` and `assignedManager`, and calls `technicianAssignmentService.createAssignmentOffer()`. If no active branch with an enabled manager exists, it throws `409 Conflict` — never silently assigning a random branch or falling back to another branch when no technician is available.
- **Reopen & Appeal:** Customers can reopen or appeal only `RESOLVED` or `CLOSED` complaints. Reopening clears `assignedTechnician`, `resolvedAt`, and `closedAt`, logs `COMPLAINT_REOPENED`, and triggers a fresh assignment cycle.
- **Audit Trail (`ComplaintHistory`):** Every transition writes an immutable `ComplaintHistory` row with `ComplaintActionType`, `performedBy`, `reason`, and optional `managerResponse`.
