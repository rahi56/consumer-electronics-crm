# 04 — Technology Stack

## Backend (`CRM/pom.xml`)
| Technology | Version / Spec | Purpose in Project |
|---|---|---|
| Java | `21` | Language target (`<java.version>21</java.version>`). |
| Spring Boot | `3.5.0` | Parent starter (`spring-boot-starter-parent`). |
| Spring Web | Managed by Boot 3.5.0 | REST controllers and JSON serialization (Jackson). |
| Spring Security | Managed by Boot 3.5.0 | Stateless JWT filter chain, BCrypt, `@PreAuthorize`. |
| Spring Data JPA / Hibernate | Managed by Boot 3.5.0 | ORM, JPQL queries, `@Lock(PESSIMISTIC_WRITE)`. |
| Spring Validation | Managed by Boot 3.5.0 | Bean Validation (`@Valid`, `@NotBlank`, `@DecimalMin`, etc.). |
| Spring Boot Actuator | Managed by Boot 3.5.0 | `/actuator/health` and `/actuator/info`. |
| MySQL Connector/J | Runtime | JDBC driver for MySQL (`jdbc:mysql://localhost:3306/crm`). |
| JJWT (`jjwt-api`, `jjwt-impl`, `jjwt-jackson`) | `0.12.6` | HS256 JWT signing and verification. |
| SpringDoc OpenAPI | `2.8.14` | Swagger UI (`/swagger-ui.html`) and `/v3/api-docs`. |
| JUnit 5 / Mockito / Spring Security Test | Managed by Boot 3.5.0 | Unit and `@WebMvcTest` slice tests. |

Note: **Lombok is explicitly not used**; all entities, DTOs, and services use explicit constructors, getters, and setters.

## Frontend (`crm-frontend/package.json`)
| Technology | Version | Purpose |
|---|---|---|
| React / React DOM | `^19.3.1` | Component UI and state. |
| Vite | `^8.3.6` | Dev server and production bundler. |
| TypeScript / JavaScript | `^7.0.2` (dev) | Mixed `.tsx`/`.ts` and `.jsx`/`.js` codebase. |
| React Router DOM | `^7.18.5` | Role-protected client routing. |
| Axios | `^1.21.1` | HTTP client with JWT request/response interceptors. |
| Leaflet & React-Leaflet | `^1.9.4` / `^5.0.0` | Interactive live tracking & location picker maps. |
| React Hook Form + Zod | `^7.92.0` / `^4.6.7` | Form handling and schema validation. |
| Tailwind CSS | `^4.3.5` | Utility-first styling. |
| Recharts / React Icons / Lucide / React Hot Toast | `^3.11.1` / `^5.7.0` / `^1.79.0` / `^2.6.1` | Charts, icons, and toast notifications. |
