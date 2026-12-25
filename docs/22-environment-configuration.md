# 22 — Environment Configuration

## Backend Variables (`application.properties` & `application-prod.properties`)

| Variable | Dev Default (`application.properties`) | Prod (`application-prod.properties`) | Description |
|---|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/crm` | Required (`${DB_URL}`) | MySQL JDBC URL |
| `DB_USERNAME` | `root` | Required (`${DB_USERNAME}`) | Database username |
| `DB_PASSWORD` | `root` | Required (`${DB_PASSWORD}`) | Database password |
| `JWT_SECRET` | Dev fallback Base64 string | Required (`${JWT_SECRET}`) | Base64-encoded >=256-bit HMAC key |
| `JWT_EXPIRATION` | `3600000` (1 hour) | `${JWT_EXPIRATION:3600000}` | Token lifetime in milliseconds |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:3000` | Required (`${CORS_ALLOWED_ORIGINS}`) | Comma-separated allowed origins |
| `ADMIN_BOOTSTRAP_ENABLED` | `false` | `false` | Enable initial `ADMIN` creation on startup |
| `ADMIN_NAME`, `ADMIN_USERNAME`, `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Empty | Empty | Initial `ADMIN` account (`password` >= 12 chars) |
| `app.auth.expose-otp-in-response` | `true` (default in `@Value`) | `false` | Controls whether OTP is returned in `/api/auth/forgot-password` |

## Frontend Variables (`crm-frontend`)
| Variable | Default | Description |
|---|---|---|
| `VITE_API_BASE_URL` | Unset (`/api`) | Backend origin (e.g. `https://api.example.com`) |
