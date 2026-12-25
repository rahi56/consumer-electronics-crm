# 07 — Entity Relationship Diagram

Derived directly from the 14 `@Entity` mappings in `com.rahim.crm`.

```mermaid
erDiagram
    branches ||--o{ users : "has"
    branches ||--o{ technician_profiles : "employs"
    branches ||--o{ complaints : "handles"
    branches ||--o{ repair_records : "executes"

    users ||--o| customers : "links_to"
    users ||--o| technician_profiles : "links_to"
    users ||--o{ technician_duty_sessions : "starts"
    users ||--o{ technician_locations : "records"
    users ||--o{ technician_assignments : "receives"
    users ||--o{ complaint_history : "performs"
    users ||--o{ repair_records : "performs"
    users ||--o{ technician_feedback : "rated_in"

    customers ||--o{ registered_products : "owns"
    customers ||--o{ complaints : "files"
    customers ||--o{ technician_feedback : "submits"

    complaints ||--o{ complaint_history : "tracks"
    complaints ||--o{ technician_assignments : "offers"
    complaints ||--o{ repair_records : "generates"
    complaints ||--o| technician_feedback : "receives"

    technician_duty_sessions ||--o{ technician_locations : "captures"
    technician_duty_sessions ||--o{ technician_assignments : "scopes"

    repair_records ||--o{ repair_part_usages : "uses"
```

Source diagram: [database-er-diagram.mmd](diagrams/database-er-diagram.mmd).

## Identity Distinction (`User.id` vs `Technician.id`)
- `users.id` (`User`) is the authentication identity and foreign key target for `complaints.assigned_manager_id`, `complaints.assigned_technician_id`, `technician_duty_sessions.technician_id`, `technician_locations.technician_id`, `technician_assignments.technician_id`, `repair_records.technician_id`, and `technician_feedback.technician_id`.
- `technician_profiles.id` (`Technician`) is used for technician profile CRUD (`GET/PUT/PATCH /api/technicians/{technicianId}`) and links 1:1 to `users.id`.
