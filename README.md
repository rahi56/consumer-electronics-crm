# Consumer Electronics After-Sales CRM

Full-stack after-sales service and field-technician dispatch platform built with **Spring Boot 3.5 (Java 21)**, **MySQL**, **Spring Security + JWT**, and a **React 19 + Vite + Leaflet** frontend.

## Documentation
Full A-to-Z architecture, database, REST API, workflow, frontend, setup, and deployment documentation is in [docs/README.md](docs/README.md):
- [System Architecture](docs/03-system-architecture.md) | [Database Design](docs/06-database-design.md) | [ER Diagram](docs/07-entity-relationship-diagram.md)
- [REST API Documentation](docs/11-api-documentation.md) | [Role & Permission Matrix](docs/10-role-and-permission-matrix.md)
- [Technician Assignment System](docs/16-technician-assignment-system.md) | [Duty & GPS Tracking](docs/17-technician-duty-and-gps-tracking.md)
- [Frontend Architecture](docs/19-frontend-architecture.md) | [Setup & Installation](docs/21-setup-and-installation.md) | [Deployment Guide](docs/26-deployment-guide.md)

## Quick Start
```bash
# Backend tests (61 unit & WebMvc tests)
mvn clean test

# Run backend
mvn spring-boot:run
```
- Swagger UI: `/swagger-ui.html`
- Actuator Health: `/actuator/health`
