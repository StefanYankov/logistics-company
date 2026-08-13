# Logistics Company System

> [!IMPORTANT]
> **Project Status: Completed**
> This repository contains the final project for the **[CSCB532 Practicum in Programming and Internet Technologies - Autumn Semester 2021/2022](https://ecatalog.nbu.bg/default.asp?V_Year=2021&YSem=5&Spec_ID=&Mod_ID=&PageShow=coursepresent&P_Menu=courses_part2&Fac_ID=3&M_PHD=&P_ID=832&TabIndex=&K_ID=50301&K_TypeID=77&l=1)** course at **[New Bulgarian University](https://nbu.bg/)** and is archived as a public educational reference.

---

## Overview

The Logistics Company System is a full-stack application for managing logistics operations, including client registration, employee and office administration, shipment registration, pricing, tracking, courier assignments, shipment lifecycle updates, and revenue reporting.

The backend is implemented as a Spring Boot modular monolith organized by business feature. The Angular frontend provides public, client, courier, clerk, and administrator workflows and uses a generated OpenAPI client for backend communication.

## Table of Contents

- [Architecture and Technologies](#architecture-and-technologies)
- [Implemented Features](#implemented-features)
- [Frontend Application Structure and Features](#frontend-application-structure-and-features)
- [Project Structure](#project-structure)
- [Installation and Setup](#installation-and-setup)
- [Configuration](#configuration)
- [API Documentation](#api-documentation)
- [Frontend API Generation](#frontend-api-generation)
- [Testing](#testing)
- [Local Testing Credentials](#local-testing-credentials)
- [License](#license)
- [Acknowledgments](#acknowledgments)
- [Repository](#repository)

## Architecture and Technologies

- **Backend:** Java 25, Spring Boot 4, Gradle 9
- **Frontend:** Angular 21, standalone components, Signals, reactive forms, zoneless change detection
- **Database:** PostgreSQL 17
- **Migrations:** Flyway
- **Security:** Spring Security with stateless JWT authentication
- **API:** REST, DTO/entity separation, OpenAPI, Swagger UI
- **Frontend API client:** OpenAPI Generator with `typescript-angular`
- **Backend testing:** JUnit 5, Mockito, AssertJ, Spring controller tests, repository tests, integration tests
- **Frontend testing:** Vitest, Angular TestBed, JSDOM
- **Containerization:** Docker and Docker Compose
- **Frontend server:** Nginx

## Implemented Features

The backend follows a package-by-feature modular-monolith structure.

### System Foundation

- Centralized `ProblemDetail` exception handling
- Jakarta Bean Validation
- Flyway database migrations and development seed data
- OpenAPI documentation and generated Angular API client

### Identity and Access Management

- Stateless JWT authentication
- BCrypt password hashing
- Role-based access control for `CLIENT`, `COURIER`, `CLERK`, and `ADMIN`
- Public client registration
- Email verification
- Single-use password reset
- Account activation and deactivation

### Client and Employee Management

- Client profile management
- Staff-assisted registration for walk-in clients
- Client search
- Administrator management of clients and employees
- Office clerks assigned to offices
- Couriers assigned to pickup and delivery operations

### Company, City, and Office Management

- Company details and update workflow
- City management
- Office creation, editing, and listing
- Office operating hours
- Address details with optional coordinates

### Shipment Management

- Shipment registration by clients and staff
- Office or address origin
- Office or address destination
- Registered or guest receiver details
- Shipment types and weight-based pricing
- Address-delivery surcharge
- Optional services with fixed or percentage-based pricing
- Shipment editing while status is `REGISTERED`
- Courier assignment for address pickup
- Shipment lifecycle updates and status history
- Public tracking-number lookup
- Client views for sent and received shipments
- Courier views for assigned pickups and deliveries

### Reporting

- Revenue reporting over a selected date range
- Shipment filtering by registering employee

## Frontend Application Structure and Features

### Core Authentication

- JWT storage and decoding through `AuthService`
- Functional HTTP interceptor for Bearer-token propagation
- Route guards for authenticated and administrator routes
- Login recovery after invalid credentials, server errors, and network failures

### Public Area

- Landing page
- Client registration
- Login
- Public shipment tracking

### Authenticated Area

- **Client:** profile, shipment registration, sent shipments, received shipments
- **Courier:** assigned pickups and deliveries
- **Clerk:** client search, quick client registration, shipment registration and operations
- **Administrator:** users, employees, companies, offices, shipments, and reports

## Project Structure

```text
LogisticsCompany/
├── 📂 .github/                      # GitHub Actions workflows
├── 📂 frontend/                     # Angular application
│   ├── 📂 src/app/api/             # Generated OpenAPI services and models
│   ├── 📂 src/app/features/        # Public, auth, client, courier, shipment, and admin features
│   ├── 📂 src/app/layouts/         # Public and authenticated layouts
│   ├── 📂 src/app/shared/          # Authentication, guards, interceptor, and shared UI
│   ├── 📄 Dockerfile
│   ├── 📄 nginx.conf
│   ├── 📄 package.json
│   └── 📄 proxy.conf.json
├── 📂 src/                          # Spring Boot application
│   ├── 📂 main/
│   │   ├── 📂 java/bg/nbu/cscb532/
│   │   │   ├── 📂 client/          # Client registration and management
│   │   │   ├── 📂 company/         # Company details
│   │   │   ├── 📂 employee/        # Clerk and courier management
│   │   │   ├── 📂 office/          # Cities, offices, and operating hours
│   │   │   ├── 📂 shared/          # Configuration, security, errors, and shared types
│   │   │   ├── 📂 shipment/        # Shipments, pricing, tracking, and reports
│   │   │   └── 📂 user/            # Users, authentication, and JWT handling
│   │   └── 📂 resources/
│   │       ├── 📂 db/migration/     # Flyway migrations
│   │       ├── 📄 application.yaml
│   │       └── 📄 application-dev.yaml
│   └── 📂 test/                     # Backend tests
├── 📄 Dockerfile
├── 📄 compose.yaml                  # Complete application stack
├── 📄 compose.dev.yaml              # PostgreSQL container for running from source
├── 📄 build.gradle
└── 📄 README.md
```

## Installation and Setup

### Prerequisites

- Docker Desktop
- Git

### 1. Clone the repository

```bash
git clone https://github.com/StefanYankov/logistics-company.git
cd logistics-company
```

### 2. Configure environment variables

Create an untracked `.env` file in the repository root:

```dotenv
DB_NAME=logistics_db
DB_USER=syankov
DB_PASSWORD=replace-with-a-local-password
JWT_SECRET=replace-with-a-base64-encoded-local-secret
```

### 3. Start the application

```bash
docker compose up --build
```

- **Frontend:** <http://localhost:4200>
- **Backend:** <http://localhost:8080>
- **Swagger UI:** <http://localhost:8080/swagger-ui/index.html>

Stop the application and preserve database data:

```bash
docker compose down
```

Delete the PostgreSQL volume and recreate the database on the next start:

```bash
docker compose down -v
```

### Run from source

Start PostgreSQL:

```bash
docker compose -f compose.dev.yaml up -d
```

Run `LogisticsCompanyApplication` from IntelliJ IDEA with:

```text
Spring profile: dev
Environment file: .env
SPRING_DOCKER_COMPOSE_ENABLED=false
```

Start the frontend:

```bash
cd frontend
npm ci
npm start
```

## Configuration

| Variable | Purpose |
|---|---|
| `DB_NAME` | PostgreSQL database name |
| `DB_USER` | PostgreSQL username |
| `DB_PASSWORD` | PostgreSQL password |
| `SPRING_DATASOURCE_URL` | JDBC connection URL |
| `SPRING_PROFILES_ACTIVE` | Active Spring profile |
| `JWT_SECRET` | Base64-encoded JWT signing key |
| `JWT_EXPIRATION_MILLISECONDS` | JWT lifetime in milliseconds |
| `FRONTEND_URL` | Frontend URL used by backend workflows |
| `CORS_ALLOWED_ORIGINS` | Allowed frontend origins |
| `SPRING_DOCKER_COMPOSE_ENABLED` | Spring Boot Docker Compose integration |

Docker Compose reads `.env` automatically. IntelliJ must be configured to load the file into the application process.

## API Documentation

Swagger UI is available at:

```text
http://localhost:8080/swagger-ui/index.html
```

To call protected endpoints:

1. Execute `POST /api/auth/login` with a local testing account.
2. Copy the returned JWT.
3. Select **Authorize**.
4. Paste the token without the `Bearer` prefix.

Public endpoints include authentication, client registration, email verification, service catalogue access, and shipment tracking.

## Frontend API Generation

Start the backend on port `8080`, then run:

```bash
cd frontend
npm run generate-api
```

Generated files are written to:

```text
frontend/src/app/api
```

Do not edit generated files manually. Regenerate the client after a backend API contract change.

## Testing

### Backend

Linux/macOS:

```bash
./gradlew clean test
```

Windows PowerShell:

```powershell
.\gradlew.bat clean test
```

### Frontend

```bash
cd frontend
npm ci
npm test -- --watch=false
npm run build
```

## Local Testing Credentials

> [!IMPORTANT]
> These accounts are created only when the `dev` profile is active. They are intended for local testing and evaluation.

| Account | Username | Password |
|---|---|---|
| Administrator | `admin` | `password123` |
| Office clerk | `clerk` | `password123` |
| Courier | `courier` | `password123` |
| Client | `client` | `password123` |

The development client includes a saved address with the alias `Home`.

## License

This project is licensed under the MIT License. See [LICENSE](LICENSE).

## Acknowledgments

- Developed for the **[CSCB532 Practicum in Programming and Internet Technologies - Autumn Semester 2021/2022](https://ecatalog.nbu.bg/default.asp?V_Year=2021&YSem=5&Spec_ID=&Mod_ID=&PageShow=coursepresent&P_Menu=courses_part2&Fac_ID=3&M_PHD=&P_ID=832&TabIndex=&K_ID=50301&K_TypeID=77&l=1)** course at [New Bulgarian University](https://nbu.bg/).
- Special thanks to the course instructor for the project requirements and academic guidance.

## Repository

[Logistics Company repository](https://github.com/StefanYankov/logistics-company)
