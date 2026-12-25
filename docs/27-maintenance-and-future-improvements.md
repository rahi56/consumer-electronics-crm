# 27 — Maintenance & Future Improvements

## Known Implementation Gaps & Limitations (Verified in Source)
1. **No Flyway/Liquibase Migrations:** Production uses `ddl-auto=validate`, so initial schema creation or column changes currently require manual SQL or running `update` in staging first.
2. **In-Memory JWT Blacklist:** `JwtService` stores blacklisted token hashes in a local `ConcurrentHashMap`; horizontal scaling requires Redis or DB-backed revocation.
3. **No Email/SMS Delivery:** `AuthService.forgetPassword` generates and stores the OTP, but no SMTP/SMS provider is integrated (`app.auth.expose-otp-in-response=false` hides it in prod).
4. **No Auth Rate Limiting:** Login and OTP endpoints lack brute-force throttling.
5. **Legacy `RoleTestController`:** `/api/test/roles/admin`, `/manager`, `/employee` use mismatched role strings (`Admin`, `MANAGER`, `EMPLOYEE`).
6. **Frontend Automated Tests:** `crm-frontend` has `eslint` and `vite build`, but no Vitest or Playwright test suite yet.

## Recommended Future Improvements
- Add Flyway (`src/main/resources/db/migration`) for deterministic schema versioning.
- Integrate SMTP/SMS notifications for OTPs, assignment offers, and complaint status updates.
- Move JWT blacklist and rate limiting to Redis for multi-instance deployments.
- Add product catalog / branch spare-parts inventory management and customer billing if required.
