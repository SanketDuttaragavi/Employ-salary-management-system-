# ACME Salary Management

A web app for an HR Manager to manage salaries for **10,000 employees across 12 countries**
and answer *"how does the org pay people?"*, replacing a set of spreadsheets.

**Stack:** Java 21 · Spring Boot 3.5 · Spring Data JPA / Hibernate · SQLite | React 19 ·
TypeScript · Vite · Mantine 9 · TanStack Query | JUnit 5 + MockMvc · Vitest + Testing Library |
Docker · GitHub Actions

▶ **Demo video:** [`docs/demo/demo.mp4`](docs/demo/demo.mp4) (about 1 minute, captioned)

| Directory | Salary change + history | Pay insights |
|---|---|---|
| ![](docs/screenshots/employees.png) | ![](docs/screenshots/salary-change.png) | ![](docs/screenshots/insights.png) |

## What it does
- **Employee directory**: server-side paginated; search by name/email/code; filter by
  country, department, job title; sort (salary sorts by USD equivalent so mixed currencies
  compare correctly). The view is kept in the URL, so it can be shared.
- **Create / edit / delete** employees. Currency is derived from the country, never typed.
- **Salary changes with an audit trail**: every change needs a reason and is appended to the
  employee's salary history (shown as a timeline with % change per step).
- **Pay insights**: org KPIs (headcount, payroll, median, interquartile range); per-country
  stats in local currency and USD; **pay bands by job title** (min / p25 / median / p75 / max),
  focusable on one country; median by department; salary distribution.
- **Seed data**: 10,000 deterministic, realistic employees with salary history, loaded
  automatically the first time the backend starts (~0.2 s).

## Run it on your laptop
Prerequisites: **Java 21 (JDK)** and **Node.js 20+**. Maven is *not* needed; the included
Maven Wrapper (`mvnw`) downloads it.

```bash
git clone -b claude/employee-salary-management-xyvcyo https://github.com/SanketDuttaragavi/Employ-salary-management-system-.git
cd Employ-salary-management-system-
```

**Terminal 1: backend** (http://localhost:8000)
```bash
cd backend
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```
On first start it creates `backend/salary.db` and seeds 10,000 employees; later starts keep
your data. To start over: `./mvnw spring-boot:run -Dspring-boot.run.arguments=--app.seed.mode=reset`.

**Terminal 2: frontend** (http://localhost:5173, proxies `/api` to :8000)
```bash
cd frontend
npm ci
npm run dev
```
Open **http://localhost:5173**.

### Or as one container
```bash
docker build -t acme-salary .
docker run -p 8000:8000 -v salary-data:/data acme-salary    # http://localhost:8000
```
The container serves the UI and API from one JVM and seeds only on first boot.

## Deploy
`render.yaml` is a Render blueprint: *New → Blueprint →* select this repo; it builds the
Dockerfile and health-checks `/api/health`. Any Docker host (Fly.io, Railway, Cloud Run, a VM)
works the same way. On ephemeral free tiers the SQLite file resets on redeploy and is re-seeded,
which is fine for a demo; attach a disk at `/data` to persist changes.

| Env var | Default | Purpose |
|---|---|---|
| `DATABASE_URL` | `jdbc:sqlite:salary.db?...` | JDBC URL |
| `SEED_MODE` | `if-empty` | `if-empty`, `reset` or `never` |
| `STATIC_DIR` | unset | Directory of the built UI to serve (set in the Docker image) |
| `CORS_ORIGINS` | `http://localhost:5173` | Comma-separated, for split dev setups |
| `PORT` | `8000` | HTTP port |

## Tests & quality
```bash
cd backend  && ./mvnw spotless:check verify        # 84 tests, formatting, JaCoCo coverage (97% lines)
cd frontend && npm run lint && npm run format:check && npm test     # 55 tests, ~4 s
```
- **Backend**: pure unit tests (FX, median/percentiles/histogram, deterministic seed generator)
  and full-stack API tests (MockMvc + real SQLite, cleaned before each test) covering CRUD,
  validation and error shapes, business rules, search/sort/paging, insight numbers against
  hand-computed data, seeding modes, and SPA serving / path traversal / CORS.
  Coverage report: `backend/target/site/jacoco/index.html`.
- **Frontend**: pure logic (URL state, formatting, validation, API client), the URL-filter
  hook (including a regression test for a debounce race), and component tests with mocked
  `fetch` for the salary-change flow, the relocation rule, the directory and insights.
- **End-to-end**: `docs/demo/record-demo.cjs` drives the real app in a browser and asserts
  outcomes (it also records the demo video).
- **CI** (`.github/workflows/ci.yml`) runs all of the above, then builds the Docker image and
  smoke-tests it.

## Repository guide
| Path | What |
|---|---|
| [`docs/REQUIREMENTS.md`](docs/REQUIREMENTS.md) | One-page requirements: goal, scope, **what's left out and why** |
| [`docs/DESIGN.md`](docs/DESIGN.md) | Architecture, data model, API, frontend structure, **trade-offs** |
| [`docs/PERFORMANCE.md`](docs/PERFORMANCE.md) | Measured latencies and how it would scale |
| [`docs/AI_USAGE.md`](docs/AI_USAGE.md) | How AI was used, the prompts, and the mistakes the process caught |
| `backend/src/main/java/com/acme/salary/domain/` | Pure logic: currencies & FX, statistics |
| `backend/src/main/java/com/acme/salary/employee/` | Entities, directory search, CRUD + salary history rules, REST controller |
| `backend/src/main/java/com/acme/salary/insights/` | Pay statistics service and controller |
| `backend/src/main/java/com/acme/salary/seed/` | Deterministic seed generator and startup seeding |
| `backend/src/main/resources/schema.sql` | Database schema and indexes |
| `frontend/src/lib/` | Pure, unit-tested UI logic |

The commit history is intentionally incremental. It shows the first version (Python/FastAPI
backend), then the switch of the backend to Java/Spring Boot with the same API contract, so
the React UI was reused unchanged.
