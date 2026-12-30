# BikeValue — Used Motorcycle Price Estimator

An explainable, deterministic used **petrol motorcycle** price estimator built for an assignment. Reviewers can inspect every single rupee of the calculation—from illustrative ex-showroom price, through depreciation, additive adjustments, cap, floor, and rounding—alongside a confidence score and reasons.

> **Illustrative data notice:** All seeded ex-showroom prices in `V2__seed_catalog_and_cities.sql` are clearly labelled `illustrative` placeholder values. Rule weights in `pricing-config.yml` are heuristic starting weights, not scraped market quotes or trained ML outputs.

---

## Live Deployment & Demo Credentials

- **Frontend (Vercel):** `<fill in your Vercel URL after deploying>`
- **Backend API (Render):** `<fill in your Render URL after deploying>`
- **Demo login:** Configured via `DEMO_USERNAME` and `DEMO_PASSWORD` environment variables (no self sign-up endpoint exists).

---

## Architecture

```text
React + TypeScript + Vite (Vercel)
        │  HTTPS + Bearer JWT
        ▼
Spring Boot 4.1.4 + Java 21 (Render Docker)
        │  Flyway + JPA + Pure Java PricingEngine
        ▼
PostgreSQL (Neon)
```

Key design choices:
- **Zero pricing logic in React.** All estimates come from `POST /api/v1/valuations`, and the Methodology screen reads live weights from `GET /api/v1/pricing/config`.
- **Pure Java `PricingEngine`.** No Spring or JPA dependencies; uses `BigDecimal` throughout and an injected `Clock` for deterministic unit testing.
- **Immutable valuation snapshots.** Each saved estimate stores inputs, breakdown lines, confidence reasons, and `pricingVersion` so historical results stay faithful even if catalog prices or weights change.
- **RFC 9457 `ProblemDetail` errors** with a `fieldErrors` map for per-field validation feedback.

---

## Repository Layout

```text
backend/
  Dockerfile
  pom.xml
  src/main/java/com/bikevalue/
    pricing/     # Pure Java PricingEngine, PricingConfig, models, enums
    auth/        # Stateless JWT, SecurityConfig, DemoUserSeeder, /auth/login
    catalog/     # /catalog, /cities, /pricing/config
    valuation/   # /valuations CRUD (create, list, detail per user)
    common/      # /health, ProblemDetail GlobalExceptionHandler, bean wiring
  src/main/resources/
    application.yml
    pricing-config.yml
    db/migration/
      V1__init.sql
      V2__seed_catalog_and_cities.sql
  src/test/java/com/bikevalue/
    pricing/PricingEngineTest.java               # Golden tests, bands, floors, invariant
    api/ApiIntegrationTest.java                  # Full MVC + H2 PostgreSQL-mode test
    api/PostgresTestcontainersIntegrationTest.java
frontend/
  vercel.json
  src/
    api/         # Fetch client (with 3s slow-server "waking up" banner) & DTO types
    auth/        # AuthContext (JWT storage)
    components/  # Layout, ConfidenceBadge
    lib/         # Zod schema & formatters
    pages/       # Login, Estimate (3-step), Result, History, Methodology
docs/
  PRICING.md     # Formulas, weights, confidence rules, worked examples
  DECISIONS.md   # Assumptions, trade-offs, design reasoning
render.yaml      # Render Blueprint for backend Docker service
```

---

## Environment Variables

### Backend (`backend/` / Render)

| Variable | Required | Description |
|---|---|---|
| `DATABASE_URL` | Yes | JDBC URL, e.g. `jdbc:postgresql://<neon-host>/neondb?sslmode=require` (use the direct or pooler Neon host **without** credentials embedded in the URL) |
| `DATABASE_SCHEMA` | No | PostgreSQL schema for Flyway & JPA (default `bikevalue` — keeps BikeValue isolated on shared databases) |
| `DATABASE_USERNAME` | Yes | PostgreSQL username (e.g. from Neon dashboard) |
| `DATABASE_PASSWORD` | Yes | PostgreSQL password (never commit!) |
| `JWT_SECRET` | Yes | **Required** (no fallback in `application.yml`). Random secret at least 32 bytes long (`render.yaml` auto-generates it) |
| `JWT_EXPIRATION_SECONDS` | No | Default `86400` (24 hours) |
| `DEMO_USERNAME` | Yes | Seeded demo user login name (seeded once on startup if absent) |
| `DEMO_PASSWORD` | Yes | Seeded demo user password (hashed with BCrypt) |
| `CORS_ALLOWED_ORIGINS` | Yes | Comma-separated origins, e.g. `https://your-app.vercel.app,http://localhost:5173` |
| `PORT` | No | Default `8080` (Render sets this automatically) |

> **Tip for Neon:** Neon gives a libpq URL like `postgresql://user:pass@host/neondb?sslmode=require&channel_binding=require`. Convert it for Spring Boot JDBC into:
> - `DATABASE_URL`: `jdbc:postgresql://<host>/neondb?sslmode=require`
> - `DATABASE_USERNAME`: `<user>`
> - `DATABASE_PASSWORD`: `<pass>`
>
> For Flyway migrations on Neon, prefer the **direct (non-pooler)** hostname in `DATABASE_URL`.

### Frontend (`frontend/` / Vercel)

| Variable | Required | Description |
|---|---|---|
| `VITE_API_BASE_URL` | Yes | e.g. `https://your-backend.onrender.com/api/v1` (or `http://localhost:8080/api/v1` locally) |

---

## Local Setup

### 1. Backend

The backend uses PostgreSQL and Flyway (`V1` schema, `V2` seed catalog/cities, `V3` `launch_year` column). `JWT_SECRET` has **no fallback** and must be set or startup will fail.

```powershell
cd backend
$env:DATABASE_URL = "jdbc:postgresql://localhost:5432/bikevalue"
$env:DATABASE_USERNAME = "postgres"
$env:DATABASE_PASSWORD = "yourpassword"
$env:JWT_SECRET = "replace-with-a-random-32-plus-byte-secret"
$env:DEMO_USERNAME = "demo@bikevalue.local"
$env:DEMO_PASSWORD = "replace-with-a-strong-demo-password"

.\mvnw.cmd spring-boot:run
```

> **Launch year rule:** Each catalog variant stores its India `launch_year` (added in Flyway `V3`). Submitting a registration year earlier than `variant.launchYear` is rejected with HTTP `400` and `fieldErrors.registrationYear` (mirrored on the frontend form).

Run tests:

```powershell
cd backend
.\mvnw.cmd test
```

*(Note: `PostgresTestcontainersIntegrationTest` runs automatically when Docker is available and skips otherwise.)*

### 2. Frontend

```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```

Visit `http://localhost:5173`. Production build check:

```bash
npm run typecheck
npm run build
```

---

## Deployment Checklist (Neon + Render + Vercel)

1. **Neon (PostgreSQL)**
   - Create a database and copy the host, database name, username, and password.
2. **Render (Backend Docker)**
   - Connect this repository and deploy using `render.yaml` (or create a Web Service with Root Directory `backend`, Runtime `Docker`).
   - Set `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `DEMO_USERNAME`, `DEMO_PASSWORD`, and `CORS_ALLOWED_ORIGINS`.
   - Flyway (`V1__init.sql`, `V2__seed_catalog_and_cities.sql`) and `DemoUserSeeder` run automatically on startup.
   - Verify `GET https://<render-url>/api/v1/health` returns `{"status":"UP","database":"UP",...}`.
3. **Vercel (Frontend)**
   - Import this repository with Root Directory `frontend`.
   - Set `VITE_API_BASE_URL=https://<render-url>/api/v1`.
   - `frontend/vercel.json` handles SPA route rewrites (`/login`, `/history`, `/methodology`, `/results/:id`).
   - Update `CORS_ALLOWED_ORIGINS` on Render to include your exact Vercel domain.

---

## Documentation

- [docs/PRICING.md](docs/PRICING.md) — full pricing formula, weights, confidence scoring, and worked golden test examples.
- [docs/DECISIONS.md](docs/DECISIONS.md) — key engineering assumptions and trade-offs.
