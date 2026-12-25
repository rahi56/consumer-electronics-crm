# 18 — Repair & Resolution Management

## Repair Execution (`ComplaintService`, `TechnicianComplaintController`)
1. **Start Work (`POST /api/technicians/complaints/{id}/start`):** Transitions `OPEN`, `UNDER_REVIEW`, or `REOPENED` → `IN_PROGRESS` and logs `WORK_STARTED`.
2. **Progress Notes (`POST /api/technicians/complaints/{id}/notes`):** Appends `REPAIR_NOTES_ADDED` history while `IN_PROGRESS`.
3. **Repair Records (`POST /api/technicians/complaints/{id}/repair-records`):** Creates a `RepairRecord` with generated `repairNumber` (`REP-xxxxxxxx`), `diagnosis`, `repairNotes`, `warrantyCovered`, and `status = PENDING`.
4. **Parts Used (`POST /api/technicians/complaints/{id}/repair-records/{repairRecordId}/parts`):** Logs `RepairPartUsage` (`partName`, `partSku`, `serialNumber`, `quantity`, `action` = `USED` | `REPLACED` | `REMOVED`, `reason`, `oldPartCondition`, `newPartCondition`, `warrantyCovered`).
5. **Resolution (`POST /api/technicians/complaints/{id}/resolve`):** Transitions complaint `IN_PROGRESS` → `RESOLVED`, records `resolutionNotes` and `resolvedAt`, marks active `RepairRecord` entries `COMPLETED`, and logs `COMPLAINT_RESOLVED`.

## Customer Tracking, Closure & Feedback
- Customers view repair records at `GET /api/customer-portal/repairs` and close resolved complaints via `POST /api/customer-portal/complaints/{id}/close`.
- Customers submit 1–5 star ratings and comments via `POST /api/customer-portal/complaints/{id}/feedback` (`TechnicianFeedbackService`), enforced as one feedback per complaint by unique constraint `uk_feedback_complaint`.
