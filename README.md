# College Event & Operations Management System (CEOMS)

![Build Status](https://img.shields.io/badge/build-passing-brightgreen) ![Java](https://img.shields.io/badge/java-21-orange) ![Spring Boot](https://img.shields.io/badge/spring--boot-3.2.5-brightgreen) ![React](https://img.shields.io/badge/react-19.2-blue) ![TypeScript](https://img.shields.io/badge/typescript-6.0-blue) ![PostgreSQL](https://img.shields.io/badge/postgresql-neon-blue) ![License](https://img.shields.io/badge/license-MIT-green) ![Vercel](https://img.shields.io/badge/vercel-live-black) ![Render](https://img.shields.io/badge/render-docker-46E3B7)

CEOMS is an enterprise full-stack platform for end-to-end college event management, student registrations, QR attendance check-in, dual-stage budget & expense bill approvals, venue/department governance, audit logging, and analytics.

- **Vercel Web App (Edge CDN + `/api` Proxy to Render):** [https://eventmanagementsystem-mocha.vercel.app/](https://eventmanagementsystem-mocha.vercel.app/)
- **Render Full-Stack App (Spring Boot 3 + Bundled React UI + Neon PostgreSQL):** [https://eventmanagementsystem-1-dfgn.onrender.com/](https://eventmanagementsystem-1-dfgn.onrender.com/)
- **OpenAPI / Swagger UI:** [https://eventmanagementsystem-1-dfgn.onrender.com/swagger-ui/index.html](https://eventmanagementsystem-1-dfgn.onrender.com/swagger-ui/index.html) *(OpenAPI 3 JSON: `/api-docs`)*

![CEOMS System Preview](docs/preview.png)

---

## Test Credentials & Role Permissions

CEOMS seeds pre-configured accounts on startup (`DataSeeder`) and supports 1-click **Quick Demo Sign-In** on `/login` as well as self-registration (`/register`):

| Role | Email | Password | Permissions & Walkthrough Scope |
|---|---|---|---|
| **SUPER_ADMIN** | `admin@ceoms.edu` | `Admin@123` | **Institutional Governance (`/dashboard`, `/events`, `/bills`, `/departments`, `/audit`, `/users`):** Institution-wide Recharts analytics, budget & event approval/rejection workflows, vendor bill approvals, department/venue management, operator assignments, and system audit logs. |
| **OPERATOR** | `operator@ceoms.edu` | `Operator@123` | **Event Coordination (`/dashboard`, `/events`, `/events/new`, `/bills`, `/attendance`, `/reports`):** Create/submit events with capacity & venue checks, upload vendor expense bills, scan/record student QR check-ins, and generate reports. |
| **STUDENT** | `student@ceoms.edu` | `Student@123` | **Campus Participation (`/dashboard`, `/events`, `/calendar`, `/media`, `/notifications`, `/settings`):** Discover approved events, register/unregister, download `.ics` calendar invites, view registration tickets, and receive event notifications. |

> **Automatic Offline Demo Engine:** If the Spring Boot backend is unreachable or timed out (`isOfflineFallbackError`), the React frontend automatically switches to a persistent `localStorage` offline demo engine (`demoStore.ts`) supporting login, registration, event lifecycle moderation, vendor bill approvals, registrations, attendance, and notifications.

---

## Architecture

```mermaid
flowchart TD
    subgraph Client ["Client Layer (React 19 + TypeScript + Vite 8)"]
        UI[React Router SPA & Recharts Dashboard]
        Axios[Axios Client /api/v1 + JWT Refresh Interceptor]
        Demo[Offline Demo Store Fallback]
    end

    subgraph Deployment ["Cloud Routing"]
        Vercel[Vercel CDN + /api/* Rewrite Proxy]
        Render[Render Multi-Stage Docker Container]
    end

    subgraph Backend ["Spring Boot 3.2.5 (Java 21)"]
        Spa[SpaController + Static /dist]
        Sec[Spring Security Stateless JWT Filter]
        WebMvc[WebMvcConfig /api/v1 Prefix]
        Serv[Transactional Services & MapStruct]
    end

    subgraph Data ["Persistence"]
        PG[(Neon PostgreSQL)]
        H2[(H2 In-Memory DB for Tests)]
    end

    UI --> Axios
    Axios -->|Online| Vercel -->|Proxy| Sec
    Render --> Spa
    Render --> Sec
    Axios -->|Unreachable| Demo
    Sec --> WebMvc --> Serv --> PG
```

---

## Tech Stack

| Layer | Technology |
|---|---|
| **Backend** | Java 21, Spring Boot 3.2.5, Spring Security (JWT), Spring Data JPA / Hibernate 6.4, MapStruct, Lombok |
| **Frontend** | React 19.2, TypeScript 6.0, Vite 8, React Hook Form, Recharts 3, Lucide Icons, Axios |
| **API Docs & Export** | SpringDoc OpenAPI 3 (`/swagger-ui/index.html`, `/api-docs`), ZXing QR, iText PDF, Apache POI |
| **Database** | PostgreSQL (Neon serverless pooler in cloud), H2 in-memory DB (`test` profile) |
| **Deployment** | Multi-stage `Dockerfile` (`node:22-slim` -> `maven:3.9-eclipse-temurin-21-alpine` -> `eclipse-temurin:21-jre-alpine`), Vercel (`vercel.json`), Docker Compose |

---

## Key Backend & Frontend Engineering Details

- **`/api/v1` Path Prefix + Root UI Hosting:** `WebMvcConfig` prefixes all `@RestController` endpoints in `com.ceoms.controller` with `/api/v1`, while `SpaController` forwards React routes (`/`, `/login`, `/register`, `/dashboard`, `/events/**`, `/bills`, `/attendance`, `/reports`, `/departments`, `/audit`, `/users`, `/media`, `/notifications`, `/settings`) to bundled `index.html`.
- **Flexible Cloud DB Configuration (`DatabaseEnvPostProcessor`):** Automatically reads optional `db.properties` or environment variables (`SPRING_DATASOURCE_URL`, `DB_URL`, `DATABASE_URL`, `dbUrl`, `NEON_DB_URL`), parses `postgres://` / `postgresql://` URIs with embedded credentials, and builds JDBC URLs cleanly.
- **Stateless Auth + Safe `@Transactional` Mapping:** `AuthService.getCurrentUser` runs under `@Transactional(readOnly = true)` with `spring.jpa.open-in-view: false`, while `AuthController.me` enforces `401 Unauthorized` if unauthenticated.
- **Multi-Tab Modules (`/api/v1`):**
  - `/api/v1/auth/*` (`register`, `login`, `refresh`, `logout`, `me`, `change-password`, `forgot-password`, `reset-password`)
  - `/api/v1/events/**` (`list`, `create`, `submit`, `approve`, `reject`, `calendar.ics`)
  - `/api/v1/dashboard/{admin,operator,student}`
  - `/api/v1/registrations/**`, `/api/v1/bills/**`, `/api/v1/attendance/**`, `/api/v1/departments/**`, `/api/v1/categories`, `/api/v1/venues`, `/api/v1/notifications/**`, `/api/v1/audit-logs/**`

---

## Setup & Deployment

### Environment Variables (Render / Docker / Production)

| Variable | Description |
|---|---|
| `DB_URL` / `DATABASE_URL` | PostgreSQL or Neon connection URI (`postgresql://user:pass@host/db?sslmode=require`) |
| `JWT_SECRET` | Base64 or >=256-bit HMAC signing secret |
| `PORT` | HTTP port injected by Render (defaults to `8080`) |
| `CORS_ORIGINS` | Allowed frontend origins (e.g. `https://eventmanagementsystem-mocha.vercel.app,http://localhost:5173`) |
| `SPRING_PROFILES_ACTIVE` | `dev` (default) or `prod` (`JPA_DDL_AUTO` defaults to `update`) |

### Option 1: Docker / Render Single-Container Full Stack

Builds React UI into `src/main/resources/static/` and runs Spring Boot:

```bash
docker build -t ceoms-app .
docker run -p 8080:8080 -e DB_URL="postgresql://..." -e JWT_SECRET="your-secret" ceoms-app
```

Or run locally with PostgreSQL via Docker Compose:

```bash
docker compose up --build -d
```

### Option 2: Vercel Frontend + Render API Proxy

`vercel.json` builds `frontend/` into `frontend/dist`, proxies `/api/:path*` to `https://eventmanagementsystem-1-dfgn.onrender.com/api/:path*`, and rewrites client SPA routes to `/index.html`.

### Option 3: Local Development

```bash
# Backend (port 8080, APIs at /api/v1/*)
mvn -f backend/pom.xml spring-boot:run

# Frontend (port 5173)
npm --prefix frontend install
npm --prefix frontend run dev
```

---

## Verification & Testing

- **Backend Integration Suite (`AllEndpointsApiIntegrationTest`, `SecurityAndOperationsIntegrationTest`, service/unit tests on H2):**
  ```bash
  mvn -f backend/pom.xml test
  ```
  Verified **11/11 tests passing**.
- **Frontend TypeScript + Vite Build:**
  ```bash
  npm --prefix frontend run build
  ```

---

## License

MIT License – Built for full-stack Java and React portfolio evaluation.
