# 09 — Authentication & Security

## Authentication Flow
```mermaid
sequenceDiagram
    participant C as Client (React)
    participant F as JwtAuthenticationFilter
    participant FL as FirstLoginPasswordChangeFilter
    participant AC as AuthController / AuthService
    participant DB as MySQL

    C->>AC: POST /api/auth/login (email, password)
    AC->>DB: Load User & verify BCrypt password
    AC-->>C: 200 OK (token, tokenType=Bearer, mustChangePassword)
    C->>F: Request with Authorization: Bearer <JWT>
    F->>F: Validate signature, expiry & blacklist
    F->>DB: Load CustomUserPrincipal
    F->>FL: Forward authenticated context
    alt mustChangePassword == true and URI != /api/auth/change-password
        FL-->>C: 403 Forbidden (Password Change Required)
    else Allowed
        FL-->>C: Proceed to Controller
    end
```

Source diagram: [authentication-flow.mmd](diagrams/authentication-flow.mmd).

## Security Components
- **`SecurityConfig`:** Stateless sessions (`SessionCreationPolicy.STATELESS`), CSRF disabled, CORS configured via `app.cors.allowed-origins`, `BCryptPasswordEncoder`, `DaoAuthenticationProvider` backed by `CustomUserDetailsService`, custom JSON `401` (`AuthenticationEntryPoint`) and `403` (`AccessDeniedHandler`) responses.
- **`JwtService`:** Signs HS256 JWTs (`subject = email`, configurable `app.jwt.secret` Base64 key and `app.jwt.expiration`, default `3600000 ms` = 1 hour). Maintains an in-memory `ConcurrentHashMap<String, Long>` of SHA-256 hashed blacklisted tokens on logout.
- **`JwtAuthenticationFilter`:** Extracts `Bearer <token>`, rejects blacklisted tokens, loads `CustomUserPrincipal` via `CustomUserDetailsService`, and sets `SecurityContextHolder`.
- **`FirstLoginPasswordChangeFilter`:** Staff-created accounts (`BRANCH_MANAGER`, `TECHNICIAN`) start with `mustChangePassword = true` and a 16-character `SecureRandom` temporary password. Until they call `POST /api/auth/change-password`, all other authenticated requests return `403 Password Change Required`.
- **Password Reset OTP:** `POST /api/auth/forgot-password` generates a 6-digit `SecureRandom` OTP valid for 5 minutes (`PasswordResetOtp`). Controlled by `app.auth.expose-otp-in-response` (`true` in dev, `false` in `application-prod.properties`).

## Security Limitations Observed in Source Code
1. **In-memory JWT blacklist:** `JwtService.blacklistTokens` is process-local; tokens logged out are not shared across multiple server instances and are cleared on restart.
2. **Legacy `RoleTestController`:** `/api/test/roles/admin` uses `@PreAuthorize("hasRole('Admin')")` and `/manager`, `/employee` reference non-existent enum roles (`MANAGER`, `EMPLOYEE`).
3. **No rate limiting:** `/api/auth/login`, `/api/auth/forgot-password`, and `/api/auth/verify-otp` do not have built-in rate limiting.
