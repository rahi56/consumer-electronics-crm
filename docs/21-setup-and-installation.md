# 21 — Setup & Installation

## Prerequisites
- **Java Development Kit (JDK):** Java 21
- **Maven:** 3.9+ (or `./mvnw` wrapper included in `CRM/`)
- **MySQL Server:** 8.0+
- **Node.js & npm:** Node 20+ and npm 10+ (for `crm-frontend`)

## 1. Database Setup
```sql
CREATE DATABASE crm CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

## 2. Backend Setup (`CRM`)
Set required environment variables (see [22 — Environment Configuration](22-environment-configuration.md)), then run:
```bash
cd CRM
export DB_URL=jdbc:mysql://localhost:3306/crm
export DB_USERNAME=<mysql-user>
export DB_PASSWORD=<mysql-password>
export JWT_SECRET=<base64-encoded-256-bit-secret>
export ADMIN_BOOTSTRAP_ENABLED=true
export ADMIN_NAME="System Admin"
export ADMIN_USERNAME=sysadmin
export ADMIN_EMAIL=admin@example.com
export ADMIN_PASSWORD="<strong-12plus-char-password>"

mvn spring-boot:run
```
- Backend runs on `http://localhost:8080`.
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Health check: `http://localhost:8080/actuator/health`

## 3. Frontend Setup (`crm-frontend`)
```bash
cd crm-frontend
npm install
npm run dev
```
- Vite dev server runs on `http://localhost:5173`.
- Configure `VITE_API_BASE_URL=http://localhost:8080` if not using a Vite `/api` proxy.
