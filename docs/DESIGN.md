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
SQL does the grouping/aggregation (`COUNT/MIN/MAX/AVG`). SQLite has no `MEDIAN`, so for
medians we stream `(group_key, salary)` ordered by key and compute exact medians in Python
(`domain/statistics.py`). For 10k rows this is ~1 ms; see `PERFORMANCE.md` for the path to
millions of rows (pre-aggregated tables or Postgres `percentile_cont`).

USD normalisation uses a static, dated FX table. Within-country stats are reported in local
currency (the meaningful unit there); cross-country views (org overview, department,
distribution) are in USD.

## API (summary)
| Method | Path | Purpose |
|---|---|---|
| GET | `/api/employees?search=&country=&department=&job_title=&sort=&order=&page=&page_size=` | paginated directory |
| POST | `/api/employees` | create |
| GET/PUT/DELETE | `/api/employees/{id}` | read / update / delete |
| POST | `/api/employees/{id}/salary` | change salary with reason (writes history) |
| GET | `/api/employees/{id}/salary-history` | history, newest first |
| GET | `/api/meta` | countries (+currency), departments, job titles for filters/forms |
| GET | `/api/insights/overview` | org KPIs |
| GET | `/api/insights/by-country` | per-country stats |
| GET | `/api/insights/by-job-title?country=` | per-title stats (optionally within a country) |
| GET | `/api/insights/by-department` | per-department stats (USD) |
| GET | `/api/insights/distribution?country=` | USD salary histogram |
