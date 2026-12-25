# 12 — Business Workflows

The platform connects four operational lifecycles:

1. **Customer Onboarding & Product Registration:** Customer registers (`/api/auth/register`), logs in, and registers purchased appliances (`POST /api/customer-portal/products`) with purchase and warranty expiry dates.
2. **Complaint Routing & Automated Dispatch:** Customer files a complaint with GPS coordinates → nearest active branch & enabled manager selected → nearest/best-scored eligible technician offered a 5-minute `PENDING` assignment.
3. **Repair Execution & Parts Logging:** Technician accepts offer → starts work (`IN_PROGRESS`) → records progress notes, `RepairRecord` diagnosis, and `RepairPartUsage` → marks `RESOLVED`.
4. **Closure, Reopen/Appeal & Feedback:** Customer either closes (`CLOSED`) and submits 1–5 star `TechnicianFeedback`, or reopens/appeals (`REOPENED`/`APPEALED`) for manager review and re-dispatch.

Detailed breakdowns:
- [13 — Complaint Management](13-complaint-management.md)
- [16 — Technician Assignment System](16-technician-assignment-system.md)
- [17 — Technician Duty & GPS Tracking](17-technician-duty-and-gps-tracking.md)
- [18 — Repair & Resolution Management](18-repair-and-resolution-management.md)
