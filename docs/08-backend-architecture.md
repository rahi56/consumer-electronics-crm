# 08 — Backend Architecture

## Layered Pattern
Every backend feature follows `Controller → Service → Repository → Entity`:
- **Controllers** (`@RestController`): Validate payloads with `@Valid`, extract `@AuthenticationPrincipal CustomUserPrincipal`, enforce role access (`@PreAuthorize` + `SecurityConfig`), and return DTOs or `ApiResponse<T>`.
- **Services** (`@Service`): Enforce business rules, branch-level authorization, `@Transactional` boundaries (`readOnly = true` on reads), and pessimistic locking (`findByIdForUpdate`).
- **Repositories** (`JpaRepository`): Spring Data derived queries, custom `@Query` JPQL aggregations, and `@Lock(LockModeType.PESSIMISTIC_WRITE)` methods.
- **Entities** (`@Entity`): JPA mappings with `@PrePersist`/`@PreUpdate` timestamps; no entities are exposed directly from controllers.

## Cross-Cutting Infrastructure
| Class | Package | Responsibility |
|---|---|---|
| `CrmApplication` | `com.rahim.crm` | Spring Boot entry point with `@EnableScheduling`. |
| `GlobalExceptionHandler` | `com.rahim.crm.exception` | Converts `MethodArgumentNotValidException` (`400` + `fieldErrors`), `IllegalArgumentException` (`400`), `IllegalStateException` (`409`), `BadCredentialsException` (`401`), `AccessDeniedException`/`DisabledException`/`LockedException` (`403`), `ResponseStatusException`, and unhandled `Exception` (`500`, logged with SLF4J) into `ErrorResponse`. |
| `OpenApiConfig` | `com.rahim.crm.config` | Configures Swagger UI metadata and `bearerAuth` HTTP Bearer JWT security scheme. |
| `RequestCorrelationFilter` | `com.rahim.crm.config` | Reads or generates `X-Request-Id`, places it into SLF4J `MDC` (`requestId`), and writes it to the HTTP response header. |
| `AdminBootstrapConfig` | `com.rahim.crm.config` | `CommandLineRunner` that creates the initial `ADMIN` user when `app.bootstrap-admin.enabled=true` and no `ADMIN` exists (enforces password length >= 12). |
| `AdminReportController` / `AdminReportService` | `controller`, `service` | Aggregates system-wide counts (`branches`, `customers`, `ACTIVE` duty sessions, `complaints` by status, unassigned complaints, average rating). |
