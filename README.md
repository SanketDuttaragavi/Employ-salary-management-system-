# ACME Salary Management

A web app for an HR Manager to manage salaries for **10,000 employees across 12 countries**
and answer *"how does the org pay people?"* — replacing a set of spreadsheets.

**Stack:** Python 3.13 · FastAPI · SQLAlchemy 2 · SQLite | React 19 · TypeScript · Vite ·
Mantine 9 · TanStack Query | pytest · Vitest + Testing Library | Docker · GitHub Actions

▶ **Demo video:** [`docs/demo/demo.mp4`](docs/demo/demo.mp4) (≈1 min, captioned)

| Directory | Salary change + history | Pay insights |
|---|---|---|
| ![](docs/screenshots/employees.png) | ![](docs/screenshots/salary-change.png) | ![](docs/screenshots/insights.png) |

## What it does
- **Employee directory** — server-side paginated; search by name/email/code; filter by
  country, department, job title; sort (salary sorts by USD equivalent so mixed currencies
  compare correctly). The view is kept in the URL, so it can be shared.
- **Create / edit / delete** employees. Currency is derived from country, never typed.
- **Salary changes with an audit trail** — every change needs a reason and is appended to the
  employee's salary history (shown as a timeline with % change per step).
- **Pay insights** — org KPIs (headcount, payroll, median, interquartile range); per-country
  stats in local currency and USD; **pay bands by job title** (min / p25 / median / p75 / max),
  focusable on one country; median by department; salary distribution.
- **Seed script** — 10,000 deterministic, realistic employees with salary history in ~0.3 s.

## Run it locally
Prerequisites: Python 3.11+, Node 20+.

```bash
# backend  (http://localhost:8000, OpenAPI docs at /docs)
cd backend
python -m venv .venv && source .venv/bin/activate
pip install -r requirements-dev.txt
python -m app.seed                                    # 10,000 employees -> backend/salary.db
uvicorn --factory app.main:create_app --reload --port 8000

# frontend  (http://localhost:5173, proxies /api to :8000)
cd frontend
npm ci
npm run dev
```

### Or as one container
```bash
docker build -t acme-salary .
docker run -p 8000:8000 -v salary-data:/data acme-salary    # http://localhost:8000
```
The container seeds on first boot only (`python -m app.seed --if-empty`) and serves the UI and
API from one process.

## Deploy
`render.yaml` is a Render blueprint: *New → Blueprint →* select this repo, and it builds the
Dockerfile and health-checks `/api/health`. Any Docker host (Fly.io, Railway, Cloud Run, a VM)
works the same way. On ephemeral free tiers the SQLite file resets on redeploy and is
re-seeded — fine for a demo; attach a volume at `/data` (or point `DATABASE_URL` at Postgres)
to persist changes.

| Env var | Default | Purpose |
|---|---|---|
| `DATABASE_URL` | `sqlite:///backend/salary.db` | SQLAlchemy URL |
| `STATIC_DIR` | unset | Directory of the built UI to serve (set in the Docker image) |
| `CORS_ORIGINS` | `http://localhost:5173` | Comma-separated, for split dev setups |

## Tests & quality
```bash
cd backend  && ruff check . && ruff format --check . && pytest --cov=app   # 69 tests, ~1 s, 99% coverage
cd frontend && npm run lint && npm run format:check && npm test            # 51 tests, ~3 s
```
- **Backend:** pure domain tests (FX, median/percentiles/histogram), API tests against a fresh
  in-memory SQLite per test (isolated, deterministic), insight numbers checked against
  hand-computed datasets, seed determinism and invariants, SPA serving/path traversal.
- **Frontend:** pure logic (URL state, formatting, validation, API client) and component tests
  with mocked `fetch` for the salary-change flow, the relocation rule, and the directory.
- **CI** (`.github/workflows/ci.yml`) runs all of the above, then builds the Docker image and
  smoke-tests it.

## Repository guide
| Path | What |
|---|---|
| [`docs/REQUIREMENTS.md`](docs/REQUIREMENTS.md) | One-page requirements: goal, scope, **what's left out and why** |
| [`docs/DESIGN.md`](docs/DESIGN.md) | Architecture, data model, API, frontend structure, **trade-offs** |
| [`docs/PERFORMANCE.md`](docs/PERFORMANCE.md) | Measured latencies and how it would scale |
| [`docs/AI_USAGE.md`](docs/AI_USAGE.md) | How AI was used, and the mistakes the process caught |
| `backend/app/domain/` | Pure logic: currencies & FX, statistics |
| `backend/app/services/` | Business rules: employees & salary history, insights |
| `backend/app/routers/` | HTTP layer |
| `backend/app/seed.py` | Deterministic seed generator |
| `frontend/src/lib/` | Pure, unit-tested UI logic |
| `docs/demo/record-demo.cjs` | Script that records the demo video |

The commit history is intentionally incremental — reading it in order shows how the solution
was built: requirements → domain → API → insights → seed → UI → tests → deploy → docs.
