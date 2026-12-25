# 26 — Deployment Guide

## Production Build
```bash
# 1. Build & test backend JAR
cd CRM
mvn clean package

# 2. Build frontend static bundle
cd ../crm-frontend
npm ci
npm run build
```

## Production Backend Launch (`prod` profile)
`application-prod.properties` enforces:
- `spring.jpa.hibernate.ddl-auto=validate` (schema must already exist in MySQL)
- `spring.jpa.show-sql=false`
- `app.auth.expose-otp-in-response=false`
- `management.endpoint.health.show-details=never`

```bash
java -jar CRM/target/CRM-1.0-SNAPSHOT.jar \
  --spring.profiles.active=prod \
  --DB_URL=jdbc:mysql://<host>:3306/crm \
  --DB_USERNAME=<db-user> \
  --DB_PASSWORD=<db-password> \
  --JWT_SECRET=<base64-256bit-secret> \
  --CORS_ALLOWED_ORIGINS=https://app.example.com
```

## Logging & Monitoring
- Console logs include `[%X{requestId:-none}]` populated by `RequestCorrelationFilter` (`X-Request-Id` header).
- Health probe: `GET /actuator/health`.
- **Database Backups:** Schedule daily `mysqldump` snapshots of the `crm` schema; never use `ddl-auto=create` or `create-drop` in production.
