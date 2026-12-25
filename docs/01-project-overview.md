# 01 — Project Overview

## Purpose & Problem Statement
The **Consumer Electronics CRM** is an after-sales service and field-technician dispatch platform. It connects customers, service branches, branch managers, field technicians, and system administrators to manage product registration, warranty checks, complaint intake, automated nearest-branch/nearest-technician dispatch, live GPS tracking, repair execution, spare-part usage, and customer feedback.

## Business Objectives
- **Fast Automated Dispatch:** Route every customer complaint to the geographically nearest active branch and offer it to the highest-ranked eligible on-duty technician using Haversine distance, workload, and fairness scoring.
- **Strict Branch Isolation:** Ensure `BRANCH_MANAGER` users can view and manage only their assigned branch's complaints, technicians, and live GPS telemetry.
- **Full Auditability:** Record every complaint state change, assignment offer, acceptance/rejection/expiration, repair record, and replaced part in persistent history tables.
- **Role-Based Portals:** Provide dedicated web workspaces for `ADMIN`, `BRANCH_MANAGER`, `TECHNICIAN`, and `CUSTOMER` roles.

## System Roles
| Role | Primary Responsibilities |
|---|---|
| `ADMIN` | Manage branches, branch managers, technicians, customers, system-wide live tracking, and dashboard reports (`GET /api/admin/reports/summary`). |
| `BRANCH_MANAGER` | Monitor branch complaints, handle unassigned fallback queues, manually assign/reassign/auto-assign technicians, review/appeal/close complaints, manage branch technicians, and view branch live GPS. |
| `TECHNICIAN` | Start/end duty sessions with GPS, stream GPS updates, accept/reject 5-minute assignment offers, start/resolve repairs, log `RepairRecord` and `RepairPartUsage` entries. |
| `CUSTOMER` | Register account, manage profile, register purchased products with warranty status, file complaints with GPS coordinates, track history, reopen/appeal/close resolved complaints, and submit technician ratings. |

## Current Scope & Known Limitations
- **Implemented:** Complete Spring Boot REST backend (`com.rahim.crm`) and React/Vite frontend (`crm-frontend`).
- **Not Implemented:** Email/SMS notification delivery (password-reset OTP is optionally returned in the HTTP response when `app.auth.expose-otp-in-response=true`), Flyway/Liquibase migrations, endpoint rate limiting, and standalone product-catalog/billing modules.

See also: [02 — Requirements & Features](02-requirements-and-features.md), [03 — System Architecture](03-system-architecture.md).
