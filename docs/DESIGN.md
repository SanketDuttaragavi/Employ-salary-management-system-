# Design notes

## Architecture

```
┌──────────────────────────┐      JSON/HTTP       ┌───────────────────────────────────────┐
│  React + Vite + Mantine  │  ─────────────────▶  │  FastAPI                               │
│  (TanStack Query, Router)│   /api/employees     │   routers/   (HTTP, validation)        │
│  pages: Employees,       │   /api/insights/*    │   services/  (business rules, stats)   │
│         Insights         │   /api/meta          │   domain/    (currency, statistics)    │
└──────────────────────────┘                      │   models.py  (SQLAlchemy ORM)          │
          ▲  in production the built UI is        └──────────────┬────────────────────────┘
          └─ served as static files by FastAPI                   │ SQLAlchemy 2.x
                                                                 ▼
                                                        SQLite (file / :memory: in tests)
```

Layering rule: **routers** only translate HTTP <-> service calls; **services** own the rules
(e.g. "a salary change writes a history row"); **domain** is pure Python with no I/O, which
keeps the most important logic (FX conversion, median/percentiles) trivially unit-testable.

## Data model

```
employees                                   salary_history
---------                                   --------------
id               PK                         id            PK
employee_code    UNIQUE  (ACME-000123)      employee_id   FK -> employees.id (cascade)
full_name                                   salary        INTEGER (new value)
email            UNIQUE                     currency
job_title        INDEX                      effective_date
department       INDEX                      reason        ("Initial", "Promotion", …)
country          INDEX (ISO-3166 alpha-2)   created_at
currency         (derived from country)
salary           INTEGER annual, local currency
hire_date
created_at / updated_at
INDEX (country, job_title)
```

Decisions:
- **Integer money**: salaries are whole units of local currency. No float rounding drift in storage.
- **Currency derived from country** in the service layer — avoids an "India / USD" class of data-entry error.
- **History as an append-only table** rather than columns on the employee — keeps the hot table narrow and gives an audit log for free.
- **Composite index (country, job_title)** backs the most common insight query (F6) and directory filters.

## Insights computation
A single scan selects only `(group_key, country, salary)`; grouping and exact statistics
(min, max, mean, median, p25, p75) run in pure Python (SQLite has no `MEDIAN`), in
`domain/statistics.py`. For 10k rows this is a few ms; see `PERFORMANCE.md` for the path to
millions of rows (pre-aggregated tables or Postgres `percentile_cont`).

USD normalisation uses a static, dated FX table. Within-country stats are reported in local
currency (the meaningful unit there); cross-country views (org overview, department,
distribution) are in USD.

## API (summary)
| Method | Path | Purpose |
|---|---|---|
| GET | `/api/employees?search=&country=&department=&job_title=&sort=&order=&page=&page_size=` | paginated directory |
| POST | `/api/employees` | create |
| GET/PATCH/DELETE | `/api/employees/{id}` | read / partial update (profile; salary only on currency-changing relocation) / delete |
| POST | `/api/employees/{id}/salary` | change salary with reason (writes history) |
| GET | `/api/employees/{id}/salary-history` | history, newest first |
| GET | `/api/meta` | countries (+currency), departments, job titles for filters/forms |
| GET | `/api/insights/overview` | org KPIs |
| GET | `/api/insights/by-country` | per-country stats |
| GET | `/api/insights/by-job-title?country=` | per-title stats (optionally within a country) |
| GET | `/api/insights/by-department` | per-department stats (USD) |
| GET | `/api/insights/distribution?country=` | USD salary histogram |
| GET | `/api/health` | liveness for the deploy platform |

Interactive OpenAPI docs are served at `/docs` when the backend runs.

## Frontend structure

```
src/
  api/        client.ts (fetch + error mapping), hooks.ts (TanStack Query), types.ts (API contract)
  lib/        pure, fully unit-tested logic: URL filter state, formatting, validation
  components/ EmployeeFormModal, SalaryChangeModal, EmployeeDrawer, PayBand, StatCard
  pages/      EmployeesPage, InsightsPage (lazy-loaded: it carries the chart library)
```

- **Server state** lives in TanStack Query; every write invalidates `employees`, `insights`
  and `meta`, so the directory, the open drawer and the charts never show stale numbers.
- **Directory state lives in the URL** (`?country=IN&sort=salary_usd&order=desc&page=3`):
  bookmarkable, shareable with a colleague, and the back button works. Changing any filter
  resets to page 1 (otherwise narrowing a filter on page 40 shows an empty table).
- **Validation is duplicated on purpose**: the client mirrors the rules for instant feedback,
  the API remains the source of truth and its messages are surfaced verbatim.

## Trade-offs

| Decision | Alternative | Why this one |
|---|---|---|
| SQLite | Postgres | Zero-ops, a single file, easily fast enough for 10k rows (see PERFORMANCE.md). SQLAlchemy keeps the swap to Postgres a config change. |
| Exact stats in Python | SQL aggregates / pre-aggregated tables | SQLite lacks `MEDIAN`/`PERCENTILE`; at 10k rows one narrow scan costs ~5–20 ms. Simpler and exact; revisit past ~1M rows. |
| No caching of insights | Cache + invalidate on write | Not needed at measured latencies; caching adds an invalidation problem for no user-visible gain. |
| Offset pagination | Keyset/cursor pagination | HR needs "jump to page N" and total counts; offset is fine at 10k. Stable ordering via an `id` tiebreak. |
| `LIKE '%term%'` search | FTS5 index | A 10k-row scan is ~10 ms. FTS5 would be the next step for fuzzy search or much larger data. |
| Salary only via a dedicated endpoint | Editable in the profile form | Guarantees every change has a reason in history. Exception: cross-currency relocation, where the old number is meaningless and the API *requires* a new salary. |
| Hard delete | Soft delete / archive | Simpler; real HR systems need leavers retained for compliance — listed as a follow-up. |
| Static FX table | Live rates | Reproducible, explainable reports; the as-of date is shown in the UI. |
| Single Docker image (FastAPI serves the SPA) | Separate frontend host + API | One deployable unit, no CORS in production, trivial to run anywhere. |
