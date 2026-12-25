# 06 — Database Design

The MySQL database (`crm`) is mapped by **14 JPA `@Entity` classes**. Hibernate manages schema updates in development (`spring.jpa.hibernate.ddl-auto=update`) and validates schema in production (`spring.jpa.hibernate.ddl-auto=validate` in `application-prod.properties`).

## Entity & Table Inventory

### 1. `users` (`User`)
- **PK:** `id` (`BIGINT`, `IDENTITY`)
- **Columns:** `name` (`VARCHAR(100)`, NOT NULL), `username` (`VARCHAR(30)`, NOT NULL, UNIQUE), `email` (`VARCHAR(254)`, NOT NULL, UNIQUE), `password` (`VARCHAR(255)`, NOT NULL), `phone` (`VARCHAR(20)`, NOT NULL), `address` (`VARCHAR(255)`, NOT NULL), `city` (`VARCHAR(100)`, NOT NULL), `state` (`VARCHAR(100)`, NOT NULL), `zip` (`VARCHAR(15)`, NOT NULL), `role` (`VARCHAR(20)`, NOT NULL, `Role`: `ADMIN`, `BRANCH_MANAGER`, `TECHNICIAN`, `CUSTOMER`), `enabled` (`BOOLEAN`, NOT NULL, default `true`), `must_change_password` (`BOOLEAN`, NOT NULL, default `false`), `technician_id` (`VARCHAR(255)`, UNIQUE, nullable), `created_at` (NOT NULL, updatable=false), `updated_at`.
- **FK:** `branch_id` → `branches(id)` (`@ManyToOne`, lazy, nullable).

### 2. `password_reset_otp` (`PasswordResetOtp`)
- **PK:** `id` (`BIGINT`, `IDENTITY`)
- **Columns:** `email` (NOT NULL), `otp` (NOT NULL), `expiry_time` (NOT NULL), `verified` (`BOOLEAN`, default `false`).

### 3. `branches` (`Branch`)
- **PK:** `id` (`BIGINT`, `IDENTITY`)
- **Columns:** `name` (`VARCHAR(100)`, NOT NULL), `code` (`VARCHAR(20)`, NOT NULL, UNIQUE), `phone` (`VARCHAR(20)`, NOT NULL), `email` (`VARCHAR(254)`, NOT NULL), `address` (`VARCHAR(255)`, NOT NULL), `city` (`VARCHAR(100)`, NOT NULL), `state` (`VARCHAR(100)`, NOT NULL), `postal_code` (`VARCHAR(15)`, NOT NULL), `active` (`BOOLEAN`, NOT NULL, default `true`), `latitude` (`DOUBLE`, NOT NULL), `longitude` (`DOUBLE`, NOT NULL), `created_at` (NOT NULL), `updated_at`.

### 4. `customers` (`Customer`)
- **PK:** `id` (`BIGINT`, `IDENTITY`)
- **Columns:** `customer_code` (`VARCHAR(30)`, NOT NULL, UNIQUE `uk_customer_code`), `full_name` (`VARCHAR(120)`, NOT NULL), `phone` (`VARCHAR(20)`), `email` (`VARCHAR(150)`), `address` (`VARCHAR(500)`), `active` (`BOOLEAN`, NOT NULL, default `true`), `created_at` (NOT NULL), `updated_at`.
- **FK:** `user_id` → `users(id)` (`@OneToOne`, lazy, UNIQUE, nullable for staff-created profiles).

### 5. `registered_products` (`RegisteredProduct`)
- **PK:** `id` (`BIGINT`, `IDENTITY`)
- **Columns:** `serial_number` (`VARCHAR(100)`, NOT NULL, UNIQUE `uk_registered_product_serial`), `product_name` (`VARCHAR(150)`, NOT NULL), `model` (`VARCHAR(100)`, NOT NULL), `purchase_date` (`DATE`, NOT NULL), `warranty_expiry_date` (`DATE`), `created_at` (NOT NULL), `updated_at` (NOT NULL).
- **FK:** `customer_id` → `customers(id)` (NOT NULL, lazy).

### 6. `technician_profiles` (`Technician`)
- **PK:** `id` (`BIGINT`, `IDENTITY`)
- **Columns:** `technician_id` (`VARCHAR(50)`, NOT NULL, UNIQUE `uk_technician_id`), `phone` (`VARCHAR(20)`), `address` (`VARCHAR(255)`), `city` (`VARCHAR(100)`), `state` (`VARCHAR(100)`), `zip` (`VARCHAR(15)`), `created_at` (NOT NULL), `updated_at`.
- **FKs:** `user_id` → `users(id)` (`@OneToOne`, NOT NULL, UNIQUE `uk_technician_user`), `branch_id` → `branches(id)` (NOT NULL).

### 7. `complaints` (`Complaint`)
- **PK:** `id` (`BIGINT`, `IDENTITY`)
- **Columns:** `complaint_number` (`VARCHAR(30)`, NOT NULL, UNIQUE), `subject` (`VARCHAR(150)`, NOT NULL), `description` (`VARCHAR(2000)`, NOT NULL), `service_latitude` (`DOUBLE`, NOT NULL), `service_longitude` (`DOUBLE`, NOT NULL), `status` (`VARCHAR(30)`, NOT NULL, `ComplaintStatus`: `OPEN`, `UNDER_REVIEW`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`, `REOPENED`, `APPEALED`), `resolution_notes` (`VARCHAR(2000)`), `resolved_at`, `closed_at`, `created_at`, `updated_at`.
- **FKs:** `customer_id` → `customers(id)` (NOT NULL), `branch_id` → `branches(id)`, `assigned_manager_id` → `users(id)`, `assigned_technician_id` → `users(id)`.
- **Indexes:** `idx_complaint_customer`, `idx_complaint_status`, `idx_complaint_branch`.

### 8. `complaint_history` (`ComplaintHistory`)
- **PK:** `id` (`BIGINT`, `IDENTITY`)
- **Columns:** `action_type` (`VARCHAR(30)`, NOT NULL, `ComplaintActionType`), `reason` (`VARCHAR(2000)`, NOT NULL), `manager_response` (`VARCHAR(2000)`), `created_at` (NOT NULL).
- **FKs:** `complaint_id` → `complaints(id)` (NOT NULL), `performed_by` → `users(id)` (NOT NULL).
- **Indexes:** `idx_history_complaint`, `idx_history_created_at`.

### 9. `technician_duty_sessions` (`TechnicianDutySession`)
- **PK:** `id` (`BIGINT`, `IDENTITY`)
- **Columns:** `started_at` (NOT NULL), `ended_at`, `start_latitude` (NOT NULL), `start_longitude` (NOT NULL), `end_latitude`, `end_longitude`, `status` (`VARCHAR(20)`, NOT NULL, `DutyStatus`: `ACTIVE`, `ENDED`).
- **FK:** `technician_id` → `users(id)` (NOT NULL).
- **Indexes:** `idx_duty_technician`, `idx_duty_status`.

### 10. `technician_locations` (`TechnicianLocation`)
- **PK:** `id` (`BIGINT`, `IDENTITY`)
- **Columns:** `latitude` (NOT NULL), `longitude` (NOT NULL), `accuracy`, `recorded_at` (NOT NULL).
- **FKs:** `technician_id` → `users(id)` (NOT NULL), `duty_session_id` → `technician_duty_sessions(id)` (NOT NULL).
- **Indexes:** `idx_location_technician_time`, `idx_location_duty_session`.

### 11. `technician_assignments` (`TechnicianAssignment`)
- **PK:** `id` (`BIGINT`, `IDENTITY`)
- **Columns:** `status` (`VARCHAR(20)`, NOT NULL, `AssignmentStatus`: `PENDING`, `ACCEPTED`, `REJECTED`, `EXPIRED`, `CANCELLED`), `assigned_at` (NOT NULL), `response_deadline` (NOT NULL), `responded_at`.
- **FKs:** `complaint_id` → `complaints(id)` (NOT NULL), `technician_id` → `users(id)` (NOT NULL), `duty_session_id` → `technician_duty_sessions(id)` (NOT NULL).
- **Indexes:** `idx_assignment_complaint`, `idx_assignment_technician`, `idx_assignment_status`, `idx_assignment_deadline`.

### 12. `repair_records` (`RepairRecord`)
- **PK:** `id` (`BIGINT`, `IDENTITY`)
- **Columns:** `repair_number` (`VARCHAR(30)`, NOT NULL, UNIQUE), `diagnosis` (`VARCHAR(1000)`, NOT NULL), `repair_notes` (`VARCHAR(2000)`, NOT NULL), `status` (`VARCHAR(30)`, NOT NULL, `RepairStatus`: `PENDING`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`), `warranty_covered` (`BOOLEAN`, NOT NULL, default `false`), `service_date` (NOT NULL), `completed_at`, `created_at` (NOT NULL), `updated_at` (NOT NULL).
- **FKs:** `complaint_id` → `complaints(id)` (NOT NULL), `technician_id` → `users(id)` (NOT NULL), `branch_id` → `branches(id)` (NOT NULL).
- **Indexes:** `idx_repair_complaint`, `idx_repair_technician`, `idx_repair_branch`.

### 13. `repair_part_usages` (`RepairPartUsage`)
- **PK:** `id` (`BIGINT`, `IDENTITY`)
- **Columns:** `part_name` (`VARCHAR(150)`, NOT NULL), `part_sku` (`VARCHAR(100)`), `serial_number` (`VARCHAR(150)`), `quantity` (`INTEGER`, NOT NULL, default `1`), `action` (`VARCHAR(30)`, NOT NULL, `RepairPartAction`: `USED`, `REPLACED`, `REMOVED`), `reason` (`VARCHAR(1000)`, NOT NULL), `old_part_condition` (`VARCHAR(500)`), `new_part_condition` (`VARCHAR(500)`), `warranty_covered` (`BOOLEAN`, NOT NULL, default `false`), `created_at` (NOT NULL).
- **FK:** `repair_record_id` → `repair_records(id)` (NOT NULL).
- **Indexes:** `idx_part_usage_repair`, `idx_part_usage_sku`.

### 14. `technician_feedback` (`TechnicianFeedback`)
- **PK:** `id` (`BIGINT`, `IDENTITY`)
- **Columns:** `rating` (`INTEGER`, NOT NULL), `comment` (`VARCHAR(1000)`), `created_at` (NOT NULL).
- **FKs:** `complaint_id` → `complaints(id)` (NOT NULL, UNIQUE `uk_feedback_complaint`), `customer_id` → `customers(id)` (NOT NULL), `technician_id` → `users(id)` (NOT NULL).
- **Indexes:** `idx_feedback_technician`, `idx_feedback_customer`.

### Cascade Behavior
All entity relationships use JPA defaults (no `CascadeType.REMOVE` or `orphanRemoval`), preserving historical business records (`complaints`, `complaint_history`, `repair_records`, `technician_assignments`, `technician_feedback`) against accidental deletion.
