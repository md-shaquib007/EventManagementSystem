# College Event & Operations Management System (CEOMS)

![Build Status](https://img.shields.io/badge/build-passing-brightgreen) ![Java](https://img.shields.io/badge/java-21-orange) ![Spring Boot](https://img.shields.io/badge/spring--boot-3.2.5-brightgreen) ![React](https://img.shields.io/badge/react-18.3-blue) ![TypeScript](https://img.shields.io/badge/typescript-5.2-blue) ![License](https://img.shields.io/badge/license-MIT-green) ![Vercel](https://img.shields.io/badge/vercel-live-black) ![CI](https://img.shields.io/badge/github--actions-passing-blue)

CEOMS is an enterprise-grade full-stack platform designed to streamline end-to-end college event management, ticketing, attendance, operations, budget approvals, vendor management, and analytics.

🌐 **Live Demo:** [https://event-management-system-ebon-one.vercel.app/register](https://event-management-system-ebon-one.vercel.app/register)

![CEOMS System Preview](docs/preview.png)

---

## 🔑 Test Credentials & Role Permissions

The platform includes pre-seeded accounts configured for each organizational role. Interviewers and evaluators can log in using any of the following accounts:

| Role | Email | Password | Permissions & Walkthrough Scope |
|---|---|---|---|
| **SUPER_ADMIN** | `admin@ceoms.edu` | `Admin@123` | **Institutional Governance:** Institutional dashboard with Recharts financial analytics, budget approval/rejection workflows, operator assignment, department metrics, and full audit logs. |
| **OPERATOR** | `operator@ceoms.edu` | `Operator@123` | **Event Coordination:** Event creation with venue capacity validation, vendor invoice upload, QR code generation for student check-ins, and task dispatching. |
| **STUDENT** | `student@ceoms.edu` | `Student@123` | **Campus Participation:** Interactive event discovery, 1-click registration, personalized ticket dashboard with downloadable QR passes, and real-time event notifications. |

> 💡 **Offline & Static Demo Mode:** When hosted on serverless preview platforms (e.g., Vercel) without an active Spring Boot connection, CEOMS gracefully transitions into interactive demo mode. Evaluators can log in with any of the accounts above to test charts, event listings, filters, and role-based views without needing to run a local database.

---

## 💼 Resume Highlights (Why This Project Stands Out)

- **Enterprise Spring Boot 3 & Java 21:** Architected with clean layered domain design (Controller-Service-Repository), Spring Security with stateless JWT filter chains, and MapStruct for zero-overhead DTO mappings.
- **Budget Approval Engine:** Built dual-stage financial approval pipeline for event budgets and vendor bills with decimal precision (`BigDecimal`) and department quota validation.
- **Dynamic Frontend Architecture:** React 18 SPA built with Vite, TypeScript, Tailwind CSS, and Recharts, featuring real-time attendance graphs and budget utilization metrics.
- **Full CI/CD & Testing Pipeline:** Comprehensive JUnit 5 and Spring Boot test coverage with in-memory H2 databases, Docker containerization, and GitHub Actions CI.

---

## Architecture Diagram

```mermaid
flowchart TD
    subgraph Client ["Client Layer (Frontend)"]
        UI[React 18 + TypeScript SPA]
        Vite[Vite Build Tool]
        Axios[Axios API Client + JWT Interceptors]
    end

    subgraph API ["Backend API Layer (Spring Boot 3)"]
        Sec[Spring Security + JWT Auth Filter]
        Ctrl[REST Controllers]
        Serv[Service Layer & Business Logic]
        Mapper[MapStruct DTO Mapping]
    end

    subgraph Data ["Persistence & Services"]
        JPA[Spring Data JPA / Hibernate]
        DB[(PostgreSQL Database)]
        Mail[Spring Mail Service]
    end

    UI --> Axios
    Axios --> Sec
    Sec --> Ctrl
    Ctrl --> Mapper
    Ctrl --> Serv
    Serv --> JPA
    JPA --> DB
    Serv --> Mail
```

---

## Tech Stack

| Layer | Technology |
|-------|------------|
| **Backend** | Java 21, Spring Boot 3.2, Spring Security (JWT), Spring Data JPA, MapStruct, Lombok |
| **Frontend** | React 18, TypeScript, Vite, Tailwind CSS, Axios, Lucide Icons |
| **API Specs** | Swagger UI / OpenAPI 3 (`/swagger-ui.html`) |
| **Database** | PostgreSQL 16 (H2 in-memory DB for test suite) |
| **Containers & Deployment** | Docker, Docker Compose, Nginx, Vercel (`vercel.json`), GitHub Actions CI |

---

## System Features

- **Authentication & Roles** – JWT Authentication, Role-based access control (Student, Organizer, Faculty, Admin).
- **Event Lifecycle** – Creation, draft, approval workflow, ticketing, QR code check-in.
- **Attendance & Check-in** – Live QR code scanner for event check-in and attendance export.
- **Budgeting & Expenses** – Approval workflows for event budgets and vendor invoices.
- **Support & Operations** – Infrastructure requests, venue booking, sound/lighting requests.
- **Analytics & Dashboard** – Real-time metrics for event attendance, budget utilization, and category breakdowns.

---

## Setup & Deployment

### Option 1: Vercel Deployment (Frontend SPA)

The repository includes `vercel.json` and `_redirects` for 1-click SPA deployment:

1. Import the repository into [Vercel Dashboard](https://vercel.com/new).
2. Set Root Directory to `EventManagementSystem/frontend`.
3. Build Command: `npm run build` | Output Directory: `dist`
4. Set Environment Variable: `VITE_API_BASE_URL=https://your-backend-api.com`

### Option 2: Docker Compose (1-Command Full Stack)

Spin up PostgreSQL, Spring Boot Backend, and React Nginx Frontend together:

```bash
docker-compose up --build -d
```

Access Points:
- **Frontend SPA**: `http://localhost:3000`
- **Backend API**: `http://localhost:8080/api/v1`
- **Swagger Documentation**: `http://localhost:8080/api/v1/swagger-ui.html`

### Option 3: Local Development

#### 1. Backend Setup
```bash
cd backend
mvn clean test package
mvn spring-boot:run
```

#### 2. Frontend Setup
```bash
cd frontend
npm install
npm run dev
```

---

## Testing & Continuous Integration

### Local Test Suite (H2 In-Memory DB)
```bash
mvn test -f backend/pom.xml
```

### Automated CI Pipeline
The repository includes a GitHub Actions workflow (`.github/workflows/ci.yml`) that automatically builds, tests, and lints both backend Java 21 services and frontend React packages on every pull request.

---

## License

MIT License – Built for full-stack Java and React portfolio development.
