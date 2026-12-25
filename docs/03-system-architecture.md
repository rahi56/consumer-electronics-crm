# 03 — System Architecture

The system uses a **modular monolithic** backend (`com.rahim.crm`) paired with a **Single Page Application** frontend (`crm-frontend`) communicating over stateless JSON REST APIs secured with Bearer JWT tokens.

## Architecture Diagram

```mermaid
flowchart LR
    subgraph Client["Frontend (React + Vite + Leaflet)"]
        UI["Role Portals (Admin / Manager / Technician / Customer)"]
        AX["Axios Client + JWT Interceptor"]
        UI --> AX
    end

    subgraph Backend["Spring Boot 3.5 Backend (Java 21)"]
        FILT["RequestCorrelationFilter -> JwtAuthenticationFilter -> FirstLoginPasswordChangeFilter"]
        SEC["Spring Security + @PreAuthorize"]
        CTRL["REST Controllers (/api/*)"]
        SVC["Service Layer (@Transactional + Pessimistic Locks)"]
        SCHED["TechnicianAssignmentScheduler (@Scheduled 30s)"]
        REPO["Spring Data JPA Repositories"]
        AX -->|HTTPS/JSON + Bearer JWT| FILT
        FILT --> SEC --> CTRL --> SVC --> REPO
        SCHED --> SVC
    end

    subgraph Data["MySQL Database (crm)"]
        DB[("14 Tables")]
        REPO --> DB
    end
```

Source diagram: [system-architecture.mmd](diagrams/system-architecture.mmd).

## Communication & Layering
1. **Frontend → Backend:** `axiosClient` sends requests to `/api/*` (configurable via `VITE_API_BASE_URL`) with `Authorization: Bearer <token>`.
2. **Filter Chain:**
   - `RequestCorrelationFilter` (`Ordered.HIGHEST_PRECEDENCE`) sets `X-Request-Id` in MDC and response headers.
   - `JwtAuthenticationFilter` parses Bearer JWTs, checks the in-memory blacklist, and populates `SecurityContextHolder` with `CustomUserPrincipal`.
   - `FirstLoginPasswordChangeFilter` blocks users with `mustChangePassword=true` from calling endpoints other than `POST /api/auth/change-password`.
3. **Layered Backend:** `Controller → Service → Repository → Entity`. Controllers accept/return DTOs (`@Valid`) and delegate business logic and transactions (`@Transactional`) to services.
4. **Scheduled Processing:** `CrmApplication` enables `@EnableScheduling`, running `TechnicianAssignmentScheduler.expireOverdueAssignments()` every `30,000 ms`.
