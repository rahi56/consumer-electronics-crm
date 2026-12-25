# 25 — Troubleshooting

| Symptom | Cause | Resolution |
|---|---|---|
| `403 Forbidden: Password Change Required` | Staff account (`BRANCH_MANAGER`/`TECHNICIAN`) still has `mustChangePassword = true`. | Call `POST /api/auth/change-password` first (`FirstLoginPasswordChangeFilter`). |
| `409 Conflict: No active branch with an enabled branch manager is available` | No `Branch` has `active = true`, valid coordinates, and an enabled `BRANCH_MANAGER`. | Activate a branch with valid lat/lon and assign an enabled manager. |
| Technician receives no automatic offer | Technician is off duty, GPS is `> 120s` old, has an active complaint, or already has a `PENDING` offer. | Start duty (`POST /api/technicians/duty/start`) or send `POST /api/technicians/location/update`. |
| Cannot end duty (`409 Conflict`) | Technician has a `PENDING` offer or an active (`OPEN`/`UNDER_REVIEW`/`IN_PROGRESS`/`REOPENED`/`APPEALED`) complaint. | Accept/reject pending offers and resolve assigned complaints first. |
| `401` on frontend / redirect to `/login?expired=true` | Missing/expired/blacklisted JWT (`app.jwt.expiration` is `3600000 ms` = 1h). | Log in again to obtain a fresh Bearer token. |
